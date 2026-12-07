package convert

import (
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
)

func TestAmneziaWGBuildsPinnedEngines(t *testing.T) {
	source, _, _, _ := wireGuardFixture()
	headerKey := base64.StdEncoding.EncodeToString([]byte(strings.Repeat("x", 32)))
	// Opening a UDP socket initializes the adapter and applies IPC. Leave keepalive
	// off, use a literal loopback endpoint and never write to the socket.
	source = strings.Replace(source, "[2001:db8:2::1]:51820", "127.0.0.1:51820", 1)
	source = strings.Replace(source, "PersistentKeepalive = 25", "PersistentKeepalive = off", 1)

	for _, tc := range []struct {
		name, settings string
		want           map[string]any
	}{
		{
			"1.0 fields",
			"Jc=4\nJmin=8\nJmax=80\nS1=30\nS2=40\nH1=100\nH2=200\nH3=300\nH4=400\n",
			map[string]any{
				"version": 1, "jc": 4, "jmin": 8, "jmax": 80, "s1": 30, "s2": 40,
				"h1": "100", "h2": "200", "h3": "300", "h4": "400",
			},
		},
		{
			"1.5 fields",
			"S3=50\nS4=8\nI1=<b 0xaabb><t>\nI2=<r 8>\nI3=<rd 3>\nI4=<rc 6>\nI5=<b 0x11>\n" +
				"J1=<c><wt 100><b 0XC>\nJ2=\nJ3=\nItime=60\n",
			map[string]any{
				"version": 1, "s3": 50, "s4": 8, "i1": "<b 0xaabb><t>",
				"i2": "<r 8>", "i3": "<rd 3>", "i4": "<rc 6>", "i5": "<b 0x11>",
				"j1": "<c><wt 100><b 0XC>", "itime": 60,
			},
		},
		{
			"2.0 fields",
			"H1=100-199\nH2=200-299\nH3=300-399\nH4=400-499\nS3=12\nS4=12\ni1=<t>\nI2=\n",
			map[string]any{
				"version": 2, "h1": "100-199", "h2": "200-299", "h3": "300-399", "h4": "400-499",
				"s3": 12, "s4": 12, "i1": "<t>",
			},
		},
		{
			"3.x fields",
			"S1=12\nS2=12\nS3=12\nS4=12\nH1=100-199\nHeaderProtectionKey=" + headerKey + "\n" +
				"ContentPaddingAddition=0-32\nRekeyAfterTime=120-125\nRekeyTimeout=5\nRejectAfterTime=180\n" +
				"KeepaliveTimeout=10\nMaxHandshakeAttempts=18\nRandomTrailers=true\nDisableCookies=true\n" +
				"I1=<b 0x11>\nI2=<r 4>\nI3=<rd 5>\nI4=<rc 6>\nI5=<t>\n",
			map[string]any{
				"version": 3, "s1": 12, "s2": 12, "s3": 12, "s4": 12, "h1": "100-199",
				"header-protection-key": headerKey, "content-padding-addition": "0-32",
				"rekey-after-time": "120-125", "rekey-timeout": "5", "reject-after-time": "180",
				"keepalive-timeout": "10", "max-handshake-attempts": "18", "random-trailers": true,
				"disable-cookies": true, "i1": "<b 0x11>", "i2": "<r 4>", "i3": "<rd 5>", "i4": "<rc 6>", "i5": "<t>",
			},
		},
		{
			"3.x without header key",
			"S1=12\nS2=12\nS3=12\nS4=12\nDisableCookies=false\nI2=\nI3=<t>\n",
			map[string]any{
				"version": 3, "s1": 12, "s2": 12, "s3": 12, "s4": 12, "disable-cookies": false, "i3": "<t>",
			},
		},
		{
			"3.x short padding without header key",
			"S1=0\nS2=5\nDisableCookies=true\n",
			map[string]any{"version": 3, "s1": 0, "s2": 5, "disable-cookies": true},
		},
	} {
		t.Run(tc.name, func(t *testing.T) {
			out, err := ConvertWireGuard(strings.Replace(source, "[Peer]", tc.settings+"\n[Peer]", 1))
			if err != nil {
				t.Fatal(err)
			}
			raw, err := config.UnmarshalRawConfig([]byte(out))
			if err != nil {
				t.Fatal(err)
			}
			if !reflect.DeepEqual(raw.Proxy[0]["amnezia-wg-option"], tc.want) {
				t.Fatal("converted AmneziaWG options differ from the source")
			}
			cfg := parseCore(t, out)
			proxy := cfg.Proxies["AmneziaWG"]
			if proxy == nil || proxy.Type() != C.WireGuard || !proxy.SupportUDP() {
				t.Fatal("the core did not build the AmneziaWG outbound")
			}
			defer proxy.Close()
			if len(cfg.Rules) != 1 || cfg.Rules[0].RuleType() != C.MATCH || cfg.Rules[0].Adapter() != wireGuardGroup {
				t.Fatal("expected all traffic to match the AmneziaWG outbound")
			}
			assertWireGuardDNS(t, cfg, "AmneziaWG", "192.0.2.53:53", "[2001:db8:1::53]:53")
			ctx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
			defer cancel()
			socket, err := proxy.ListenPacketContext(ctx, &C.Metadata{NetWork: C.UDP, DstIP: netip.MustParseAddr("192.0.2.53"), DstPort: 53})
			if err != nil {
				t.Fatalf("the pinned engine failed to apply the emitted config: %v", err)
			}
			if err := socket.Close(); err != nil {
				t.Fatal(err)
			}
		})
	}
}

// Without a header protection key the v3 engine sends a padding shorter than its 12-byte
// nonce: the initiation must leave the device intact with exactly S1 bytes before it.
func TestAmneziaWGv3SendsShortPaddingWithoutKey(t *testing.T) {
	source, _, _, _ := wireGuardFixture()
	source = strings.Replace(source, "PersistentKeepalive = 25", "PersistentKeepalive = off", 1)
	for _, padding := range []int{0, 5, 11} {
		t.Run(fmt.Sprint("S1=", padding), func(t *testing.T) {
			peer, err := net.ListenUDP("udp4", &net.UDPAddr{IP: net.IPv4(127, 0, 0, 1)})
			if err != nil {
				t.Fatal(err)
			}
			defer peer.Close()
			settings := fmt.Sprintf("S1=%d\nDisableCookies=true\n[Peer]", padding)
			out, err := ConvertWireGuard(strings.NewReplacer(
				"[Peer]", settings, "[2001:db8:2::1]:51820", peer.LocalAddr().String(),
			).Replace(source))
			if err != nil {
				t.Fatal(err)
			}
			cfg := parseCore(t, out)
			proxy := cfg.Proxies["AmneziaWG"]
			defer proxy.Close()
			ctx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
			defer cancel()
			socket, err := proxy.ListenPacketContext(ctx, &C.Metadata{NetWork: C.UDP, DstIP: netip.MustParseAddr("192.0.2.53"), DstPort: 53})
			if err != nil {
				t.Fatal(err)
			}
			defer socket.Close()
			// A write right after the device starts can be lost before it triggers a handshake: retry it.
			buf := make([]byte, 2048)
			var n int
			for attempt := 1; ; attempt++ {
				if _, err := socket.WriteTo([]byte{0}, &net.UDPAddr{IP: net.IPv4(192, 0, 2, 53), Port: 53}); err != nil {
					t.Fatal(err)
				}
				peer.SetReadDeadline(time.Now().Add(500 * time.Millisecond))
				if n, _, err = peer.ReadFrom(buf); err == nil {
					t.Logf("initiation after write %d", attempt)
					break
				}
				if attempt == 12 {
					t.Fatalf("no handshake initiation reached the peer: %v", err)
				}
			}
			if n != padding+148 {
				t.Fatalf("initiation of %d bytes, want S1 + 148 = %d", n, padding+148)
			}
		})
	}
}

func TestAmneziaWGRejectsUnsupportedOptions(t *testing.T) {
	source, private, public, psk := wireGuardFixture()
	const marker = "synthetic-private-input"
	const paddings = "S1=12\nS2=12\nS3=12\nS4=12\n"
	headerKey := base64.StdEncoding.EncodeToString([]byte(strings.Repeat("x", 32)))
	for _, tc := range []struct{ name, settings, message string }{
		{"unknown option", "Jc=4\n" + marker + "=" + private, "unsupported WireGuard or AmneziaWG setting"},
		{"duplicate", "H1=100\nh1=" + marker, "duplicate"},
		{"unknown version", "Version=4\nI1=<t>", "unsupported WireGuard or AmneziaWG setting"},
		{"empty signatures", "I1=\nI2=", "AmneziaWG settings are empty or disabled"},
		{"disabled settings", "Jc=0\nJmin=0\nJmax=0\nS1=0\nItime=0", "AmneziaWG settings are empty or disabled"},
		{"bad junk count", "Jc=-1", "Jc must be between"},
		{"unbounded junk count", "Jc=129\nJmax=80", "Jc must be between"},
		{"junk size reversed", "Jc=4\nJmin=80\nJmax=8", "Jmin must be at most Jmax"},
		{"colliding legacy packet sizes", "S2=10\nS3=38", "must produce distinct packet sizes"},
		{"rewritten legacy header", "H1=2-10", "would be replaced by the legacy engine"},
		{"rewritten zero range", "H1=0-0", "would be replaced by the legacy engine"},
		{"overlapping header ranges", "H1=100-200\nH2=200-300", "must not overlap"},
		{"reversed header range", "H1=200-100", "H1 must be an unsigned number"},
		{"bad header", "H1=" + marker, "H1 must be an unsigned number"},
		{"legacy gap in I", "I1=\nI2=<t>", "I packets must be numbered consecutively"},
		{"legacy gap in J", "J3=<t>", "J packets must be numbered consecutively"},
		{"legacy generator syntax", "I1=<123 >", "I1 must be a valid"},
		{"legacy invalid timestamp syntax", "I1=<t >", "I1 must be a valid"},
		{"legacy random negative", "I1=<r -3>", "I1 must be a valid"},
		{"legacy trailing junk", "I1=<b 0x11>" + marker, "I1 must be a valid"},
		{"legacy bad hex", "I1=<b 0x" + marker + ">", "I1 must be a valid"},
		{"legacy bad interval", "Itime=9223372036854775807", "Itime must be a nonnegative interval"},
		{"legacy-only with range", "J1=<t>\nH1=100-199", "conflict with ranged headers"},
		{"legacy-only with v3", paddings + "Itime=60\nRandomTrailers=true", "conflict with ranged headers or version 3"},
		{"bad header key", paddings + "HeaderProtectionKey=" + marker, "HeaderProtectionKey must be"},
		{"header key requires nonce padding", "S1=12\nS2=12\nS3=12\nHeaderProtectionKey=" + headerKey, "S1–S4 to be at least 12"},
		{"v3 header overlap", paddings + "RandomTrailers=true\nH1=2", "must not overlap"},
		{"v3 bad range", paddings + "RekeyTimeout=9-3", "RekeyTimeout must be an unsigned number"},
		{"v3 bad bool", paddings + "RandomTrailers=" + marker, "RandomTrailers must be true or false"},
		{"v3 legacy tag", paddings + "RandomTrailers=true\nI4=<c>", "I4 must be a valid"},
	} {
		t.Run(tc.name, func(t *testing.T) {
			out, err := ConvertWireGuard(strings.Replace(source, "[Peer]", tc.settings+"\n[Peer]", 1))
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
