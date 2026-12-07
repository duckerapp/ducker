package convert

import (
	"bytes"
	"context"
	"encoding/base64"
	"fmt"
	"net"
	"net/netip"
	"reflect"
	"strings"
	"testing"
	"time"

	"github.com/metacubex/mihomo/config"
	C "github.com/metacubex/mihomo/constant"
	"github.com/metacubex/mihomo/dns"
)

func wireGuardFixture() (source, private, public, psk string) {
	private = base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{1}, 32))
	public = base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{2}, 32))
	psk = base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{3}, 32))
	source = fmt.Sprintf(`[Interface]
PrivateKey = %s
Address = 192.0.2.7/24, 2001:db8:1::7/64
DNS = 192.0.2.53, 2001:db8:1::53
MTU = 1380

[Peer]
PublicKey = %s
PresharedKey = %s
Endpoint = [2001:db8:2::1]:51820
AllowedIPs = ::/0, 0.0.0.0/0
PersistentKeepalive = 25
`, private, public, psk)
	return source, private, public, psk
}

func TestWireGuardPreservesOptions(t *testing.T) {
	source, private, public, psk := wireGuardFixture()
	source = "\ufeff# example\n" + strings.ReplaceAll(source, "[Interface]", "[interface] # local")
	out, err := ConvertWireGuard(strings.ReplaceAll(source, "\n", "\r\n"))
	if err != nil {
		t.Fatal(err)
	}
	raw, err := config.UnmarshalRawConfig([]byte(out))
	if err != nil {
		t.Fatal(err)
	}
	want := []map[string]any{{
		"name": "WireGuard", "type": "wireguard", "private-key": private, "udp": true,
		"server": "2001:db8:2::1", "port": 51820,
		"ip": "192.0.2.7/24", "ipv6": "2001:db8:1::7/64", "mtu": 1380, "persistent-keepalive": 25,
		"peers": []any{map[string]any{
			"server": "2001:db8:2::1", "port": 51820, "public-key": public, "pre-shared-key": psk,
			"allowed-ips": []any{"::/0", "0.0.0.0/0"},
		}},
	}}
	if !reflect.DeepEqual(raw.Proxy, want) {
		t.Fatal("converted WireGuard options differ from the source")
	}
	cfg := parseCore(t, out)
	if proxy := cfg.Proxies["WireGuard"]; proxy == nil || proxy.Type() != C.WireGuard || !proxy.SupportUDP() {
		t.Fatal("the core did not build a WireGuard outbound with UDP support")
	}
	defer cfg.Proxies["WireGuard"].Close()
	if len(cfg.Rules) != 1 || cfg.Rules[0].RuleType() != C.MATCH || cfg.Rules[0].Adapter() != wireGuardGroup {
		t.Fatal("the dual-stack profile must route both families to the node's group")
	}
	// Rule mode lists only groups: without one the «Прокси» tab would be empty.
	if got := members(t, cfg, wireGuardGroup); !reflect.DeepEqual(got, []string{"WireGuard(WireGuard)"}) {
		t.Fatalf("%s: %v, want only the WireGuard node", wireGuardGroup, got)
	}
	if len(cfg.DNS.ProxyServerNameserver) != 0 {
		t.Fatal("a literal endpoint does not need a bootstrap resolver")
	}
	assertWireGuardDNS(t, cfg, "WireGuard", "192.0.2.53:53", "[2001:db8:1::53]:53")

	// With the template the node joins its groups and the profile's own group is dropped (D-493).
	templated, templatedCfg := withTemplate(t, out)
	defer templatedCfg.Proxies["WireGuard"].Close()
	if got := members(t, templatedCfg, mainGroup); !reflect.DeepEqual(got, []string{autoGroup + "(Fallback)", "WireGuard(WireGuard)"}) {
		t.Fatalf("%s: %v, want the WireGuard node", mainGroup, got)
	}
	if strings.Contains(templated, wireGuardGroup+"\n") || templatedCfg.Proxies[wireGuardGroup] != nil {
		t.Fatal("the native profile's own group reached the template")
	}
}

func TestWireGuardSingleFamily(t *testing.T) {
	_, private, public, _ := wireGuardFixture()
	for _, tc := range []struct {
		name, address, allowed, unavailable, available, dns string
	}{
		{"IPv4 only", "192.0.2.7", "0.0.0.0/0", "2001:db8::1", "192.0.2.53", "1.0.0.1:53"},
		{"IPv4 with both defaults", "192.0.2.7/32", "0.0.0.0/0, ::/0", "2001:db8::1", "192.0.2.53", "1.0.0.1:53"},
		{"IPv6 only", "2001:db8:1::7/64", "::/0", "192.0.2.53", "2001:db8::1", "[2606:4700:4700::1001]:53"},
	} {
		t.Run(tc.name, func(t *testing.T) {
			source := fmt.Sprintf("[Interface]\nPrivateKey=%s\nAddress=%s\n[Peer]\nPublicKey=%s\nAllowedIPs=%s\nEndpoint=peer.example:51820\nPersistentKeepalive=off", private, tc.address, public, tc.allowed)
			out, err := ConvertWireGuard(source)
			if err != nil {
				t.Fatal(err)
			}
			raw, err := config.UnmarshalRawConfig([]byte(out))
			if err != nil {
				t.Fatal(err)
			}
			peer := raw.Proxy[0]["peers"].([]any)[0].(map[string]any)
			var wantAllowed []any
			for _, route := range strings.Split(tc.allowed, ", ") {
				wantAllowed = append(wantAllowed, route)
			}
			if !reflect.DeepEqual(peer["allowed-ips"], wantAllowed) || raw.Proxy[0]["persistent-keepalive"] != 0 {
				t.Fatal("AllowedIPs or disabled keepalive changed")
			}
			cfg := parseCore(t, out)
			defer cfg.Proxies["WireGuard"].Close()
			if len(cfg.Rules) != 2 || cfg.Rules[0].RuleType() != C.IPCIDR || cfg.Rules[0].Adapter() != "REJECT" || cfg.Rules[1].RuleType() != C.MATCH {
				t.Fatal("the unavailable family must be rejected before the WireGuard catch-all")
			}
			for ip, want := range map[string]string{tc.unavailable: "REJECT", tc.available: wireGuardGroup} {
				target := &C.Metadata{DstIP: netip.MustParseAddr(ip)}
				var got string
				for _, rule := range cfg.Rules {
					if matched, proxy := rule.Match(target, C.RuleMatchHelper{}); matched {
						got = proxy
						break
					}
				}
				if got != want {
					t.Fatalf("destination %s matched %s, expected %s", ip, got, want)
				}
			}
			if bootstrap := cfg.DNS.ProxyServerNameserver; len(bootstrap) != 1 || bootstrap[0].Net != "system" {
				t.Fatal("the endpoint hostname needs the system bootstrap resolver")
			}
			assertWireGuardDNS(t, cfg, "WireGuard", tc.dns)
		})
	}
}

// wg-quick files that the importer accepts without changing their meaning: repeated lists
// (wgcf writes one line per family), ListenPort, search domains and DNS of a missing family.
func TestWireGuardAcceptsWgQuickVariants(t *testing.T) {
	_, private, public, _ := wireGuardFixture()
	for _, tc := range []struct {
		name, iface, allowed, ip, ipv6 string
		wantAllowed                    []any
		dns                            []string
	}{
		{
			"wgcf repeats", "Address = 172.16.0.2/32\nAddress = 2001:db8:1::2/128\nDNS = 192.0.2.53\nDNS = 2001:db8:1::53\nMTU = 1280\nListenPort = 51820",
			"AllowedIPs = 0.0.0.0/0\nAllowedIPs = ::/0", "172.16.0.2/32", "2001:db8:1::2/128",
			[]any{"0.0.0.0/0", "::/0"}, []string{"192.0.2.53:53", "[2001:db8:1::53]:53"},
		},
		{
			"search domain only", "Address = 192.0.2.7/24, 2001:db8:1::7/64\nDNS = corp.example",
			"AllowedIPs = 0.0.0.0/0, ::/0", "192.0.2.7/24", "2001:db8:1::7/64",
			[]any{"0.0.0.0/0", "::/0"}, []string{"1.0.0.1:53", "[2606:4700:4700::1001]:53"},
		},
		{
			"search domain skipped", "Address = 192.0.2.7/24, 2001:db8:1::7/64\nDNS = corp.example, 192.0.2.53",
			"AllowedIPs = 0.0.0.0/0, ::/0", "192.0.2.7/24", "2001:db8:1::7/64",
			[]any{"0.0.0.0/0", "::/0"}, []string{"192.0.2.53:53"},
		},
		{
			"DNS of a missing family skipped", "Address = 192.0.2.7/24\nDNS = 2001:db8:1::53, 192.0.2.53",
			"AllowedIPs = 0.0.0.0/0", "192.0.2.7/24", "",
			[]any{"0.0.0.0/0"}, []string{"192.0.2.53:53"},
		},
	} {
		t.Run(tc.name, func(t *testing.T) {
			source := fmt.Sprintf("[Interface]\nPrivateKey = %s\n%s\n\n[Peer]\nPublicKey = %s\n%s\nEndpoint = peer.example:2408\n", private, tc.iface, public, tc.allowed)
			out, err := ConvertWireGuard(source)
			if err != nil {
				t.Fatal(err)
			}
			raw, err := config.UnmarshalRawConfig([]byte(out))
			if err != nil {
				t.Fatal(err)
			}
			proxy := raw.Proxy[0]
			ip, _ := proxy["ip"].(string)
			ipv6, _ := proxy["ipv6"].(string)
			peer := proxy["peers"].([]any)[0].(map[string]any)
			if ip != tc.ip || ipv6 != tc.ipv6 || !reflect.DeepEqual(peer["allowed-ips"], tc.wantAllowed) {
				t.Fatalf("addresses %q %q or routes %v differ from the source", ip, ipv6, peer["allowed-ips"])
			}
			if strings.Contains(out, "51820") {
				t.Fatal("ListenPort reached the profile")
			}
			cfg := parseCore(t, out)
			defer cfg.Proxies["WireGuard"].Close()
			assertWireGuardDNS(t, cfg, "WireGuard", tc.dns...)
		})
	}
}

func TestWireGuardSendsReserved(t *testing.T) {
	source, _, _, _ := wireGuardFixture()
	for _, tc := range []struct{ name, iface, peer string }{
		{"interface bytes", "Reserved = 83, 128, 39", ""},
		{"peer brackets", "", "Reserved = [83,128,39]"},
		{"peer client_id", "", "Reserved = U4An"},
		{"interface client_id", "reserved = U4An", ""},
	} {
		t.Run(tc.name, func(t *testing.T) {
			peer, err := net.ListenUDP("udp4", &net.UDPAddr{IP: net.IPv4(127, 0, 0, 1)})
			if err != nil {
				t.Fatal(err)
			}
			defer peer.Close()
			out, err := ConvertWireGuard(strings.NewReplacer(
				"MTU = 1380", "MTU = 1380\n"+tc.iface,
				"PersistentKeepalive = 25", "PersistentKeepalive = off\n"+tc.peer,
				"[2001:db8:2::1]:51820", peer.LocalAddr().String(),
			).Replace(source))
			if err != nil {
				t.Fatal(err)
			}
			cfg := parseCore(t, out)
			proxy := cfg.Proxies["WireGuard"]
			defer proxy.Close()
			ctx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
			defer cancel()
			socket, err := proxy.ListenPacketContext(ctx, &C.Metadata{NetWork: C.UDP, DstIP: netip.MustParseAddr("192.0.2.53"), DstPort: 53})
			if err != nil {
				t.Fatal(err)
			}
			defer socket.Close()
			if _, err := socket.WriteTo([]byte{0}, &net.UDPAddr{IP: net.IPv4(192, 0, 2, 53), Port: 53}); err != nil {
				t.Fatal(err)
			}
			buf := make([]byte, 2048)
			peer.SetReadDeadline(time.Now().Add(2 * time.Second))
			n, _, err := peer.ReadFrom(buf)
			if err != nil {
				t.Fatalf("no handshake initiation reached the peer: %v", err)
			}
			if n != 148 || !bytes.Equal(buf[:4], []byte{1, 83, 128, 39}) {
				t.Fatalf("initiation of %d bytes starts with %v, want 148 bytes starting with [1 83 128 39]", n, buf[:4])
			}
		})
	}
}

func assertWireGuardDNS(t *testing.T, cfg *config.Config, proxyName string, addresses ...string) {
	t.Helper()
	resolver := cfg.DNS
	if !resolver.Enable || !resolver.IPv6 || len(resolver.Fallback) != 0 || len(resolver.DirectNameServer) != 0 {
		t.Fatal("expected DNS with IPv6 support and no direct resolver or fallback")
	}
	for _, nameservers := range [][]dns.NameServer{resolver.NameServer, resolver.DefaultNameserver} {
		if len(nameservers) != len(addresses) {
			t.Fatal("wrong number of tunnel DNS servers")
		}
		for i, ns := range nameservers {
			if ns.Addr != addresses[i] || ns.ProxyName != proxyName || ns.Net != "" {
				t.Fatalf("expected UDP DNS through %s at %s", proxyName, addresses[i])
			}
		}
	}
}

func TestWireGuardRejectsUnsupportedAndMalformedFiles(t *testing.T) {
	source, private, public, psk := wireGuardFixture()
	const marker = "synthetic-private-input"
	for _, tc := range []struct{ name, old, replacement, message string }{
		{"no native sections", source, "ss://" + marker, "expected [Interface] or [Peer]"},
		{"repeated interface", "[Peer]", "[Interface]\n[Peer]", "expected one [Interface]"},
		{"second peer", "[Peer]", "[Peer]\n[Peer] # " + marker, "expected one [Peer]"},
		{"wrong section", "[Peer]", "[" + marker + "]", "expected [Interface] or [Peer]"},
		{"malformed setting", "MTU = 1380", marker, "Name = Value"},
		{"duplicate key", "MTU = 1380", "MTU = 1380\nmtu = " + marker, "duplicate"},
		{"private key", private, marker, "PrivateKey"},
		{"loose base64", private, private[:42] + "F=", "PrivateKey"},
		{"short public key", public, "AQ==", "PublicKey"},
		{"invalid preshared key", psk, marker, "PresharedKey"},
		{"missing endpoint", "Endpoint = [2001:db8:2::1]:51820\n", "", "Endpoint"},
		{"unbracketed IPv6", "[2001:db8:2::1]", "2001:db8:2::1", "Endpoint"},
		{"wrong endpoint port", "51820", "65536", "Endpoint"},
		{"bad address", "192.0.2.7/24", marker, "Address"},
		{"too many addresses", "192.0.2.7/24", "192.0.2.7/24, 192.0.2.8/24", "Address supports one"},
		{"selective route", "0.0.0.0/0", "192.0.2.0/24", "selective routes"},
		{"missing family route", "::/0, ", "", "default route for each address family"},
		{"noncanonical default", "0.0.0.0/0", "192.0.2.1/0", "default routes"},
		{"DNS neither address nor domain", "192.0.2.53", marker + ":53", "DNS supports unicast IP addresses and search domains"},
		{"DNS family unavailable", "Address = 192.0.2.7/24, 2001:db8:1::7/64\nDNS = 192.0.2.53, 2001:db8:1::53", "Address = 2001:db8:1::7/64\nDNS = 192.0.2.53", "DNS needs a tunnel Address"},
		{"low IPv6 MTU", "1380", "1200", "MTU"},
		{"invalid keepalive", "= 25", "= -1", "PersistentKeepalive"},
		{"reserved two bytes", "MTU = 1380", "MTU = 1380\nReserved = 1, 2", "Reserved must be three bytes"},
		{"reserved over 255", "= 25", "= 25\nReserved = 1, 2, 256", "Reserved must be three bytes"},
		{"reserved negative", "= 25", "= 25\nReserved = -1, 2, 3", "Reserved must be three bytes"},
		{"reserved open bracket", "= 25", "= 25\nReserved = [1, 2, 3", "Reserved must be three bytes"},
		{"reserved long client_id", "= 25", "= 25\nReserved = AQIDBA==", "Reserved must be three bytes"},
		{"reserved not base64", "= 25", "= 25\nReserved = " + marker, "Reserved must be three bytes"},
		{"reserved twice", "MTU = 1380\n\n[Peer]", "MTU = 1380\nReserved = 1, 2, 3\n\n[Peer]\nReserved = AQID", "Reserved must appear once"},
		{"unsupported table", "MTU = 1380", "Table = " + marker, "unsupported WireGuard or AmneziaWG setting"},
		{"unsupported hook", "MTU = 1380", "PostUp = " + marker, "unsupported WireGuard or AmneziaWG setting"},
		{"unsupported fwmark", "MTU = 1380", "FwMark = " + marker, "unsupported WireGuard or AmneziaWG setting"},
		{"unsupported save", "MTU = 1380", "SaveConfig = " + marker, "unsupported WireGuard or AmneziaWG setting"},
		{"unknown field", "MTU = 1380", marker + " = " + private, "unsupported WireGuard or AmneziaWG setting"},
	} {
		t.Run(tc.name, func(t *testing.T) {
			out, err := ConvertWireGuard(strings.Replace(source, tc.old, tc.replacement, 1))
			if err == nil || out != "" {
				t.Fatal("expected rejection with an empty result")
			}
			for _, sensitive := range []string{marker, private, public, psk, "2001:db8:2::1"} {
				if strings.Contains(err.Error(), sensitive) {
					t.Fatal("error contains source data")
				}
			}
			if !strings.Contains(err.Error(), tc.message) {
				t.Fatalf("expected %q in error, got %q", tc.message, err)
			}
		})
	}
}
