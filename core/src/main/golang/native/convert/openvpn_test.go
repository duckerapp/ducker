package convert

import (
	"crypto/ecdsa"
	"crypto/elliptic"
	"crypto/rand"
	"crypto/x509"
	"crypto/x509/pkix"
	"encoding/hex"
	"encoding/pem"
	"errors"
	"math/big"
	"reflect"
	"strings"
	"testing"
	"time"

	"github.com/metacubex/mihomo/config"
	C "github.com/metacubex/mihomo/constant"
)

// openVPNKeys is synthetic key material made for each run; no real key enters the repository.
type openVPNKeys struct{ ca, cert, key, otherKey, static, v2 string }

func newOpenVPNKeys(t *testing.T) openVPNKeys {
	t.Helper()
	newKey := func() *ecdsa.PrivateKey {
		key, err := ecdsa.GenerateKey(elliptic.P256(), rand.Reader)
		if err != nil {
			t.Fatal(err)
		}
		return key
	}
	certificate := func(template, parent *x509.Certificate, public *ecdsa.PublicKey, signer *ecdsa.PrivateKey) string {
		der, err := x509.CreateCertificate(rand.Reader, template, parent, public, signer)
		if err != nil {
			t.Fatal(err)
		}
		return string(pem.EncodeToMemory(&pem.Block{Type: "CERTIFICATE", Bytes: der}))
	}
	privateKey := func(key *ecdsa.PrivateKey) string {
		der, err := x509.MarshalPKCS8PrivateKey(key)
		if err != nil {
			t.Fatal(err)
		}
		return string(pem.EncodeToMemory(&pem.Block{Type: "PRIVATE KEY", Bytes: der}))
	}
	random := func(n int) []byte {
		data := make([]byte, n)
		if _, err := rand.Read(data); err != nil {
			t.Fatal(err)
		}
		return data
	}
	now := time.Now()
	caKey, clientKey := newKey(), newKey()
	caTemplate := &x509.Certificate{
		SerialNumber: big.NewInt(1), Subject: pkix.Name{CommonName: "Synthetic CA"}, NotBefore: now.Add(-time.Hour),
		NotAfter: now.Add(time.Hour), IsCA: true, BasicConstraintsValid: true, KeyUsage: x509.KeyUsageCertSign,
	}
	clientTemplate := &x509.Certificate{
		SerialNumber: big.NewInt(2), Subject: pkix.Name{CommonName: "synthetic-client"}, NotBefore: now.Add(-time.Hour),
		NotAfter: now.Add(time.Hour), ExtKeyUsage: []x509.ExtKeyUsage{x509.ExtKeyUsageClientAuth},
	}
	static := hex.EncodeToString(random(256))
	var lines []string
	for i := 0; i < len(static); i += 32 {
		lines = append(lines, static[i:i+32])
	}
	return openVPNKeys{
		ca:       certificate(caTemplate, caTemplate, &caKey.PublicKey, caKey),
		cert:     certificate(clientTemplate, caTemplate, &clientKey.PublicKey, caKey),
		key:      privateKey(clientKey),
		otherKey: privateKey(newKey()),
		static: "#\n# 2048 bit OpenVPN static key\n#\n-----BEGIN OpenVPN Static key V1-----\n" +
			strings.Join(lines, "\n") + "\n-----END OpenVPN Static key V1-----\n",
		v2: string(pem.EncodeToMemory(&pem.Block{Type: "OpenVPN tls-crypt-v2 client key", Bytes: random(256 + 98)})),
	}
}

func (k openVPNKeys) fill(source string) string {
	return strings.NewReplacer("{CA}", k.ca, "{CERT}", k.cert, "{KEY}", k.key, "{TA}", k.static, "{V2}", k.v2).Replace(source)
}

// One shape per profile source in F-822, with synthetic hosts and keys.
const (
	openVPNAccessServer = `# Automatically generated OpenVPN client config file
# Note: this config file contains inline private keys
#       and therefore should be kept confidential!
# OVPN_ACCESS_SERVER_PROFILE=user@vpn.example.net/AUTOLOGIN
setenv FORWARD_COMPATIBLE 1
client
server-poll-timeout 4
nobind
remote vpn.example.net 443 tcp
remote vpn.example.net 1194 udp
remote 192.0.2.10 1194 udp
dev tun
dev-type tun
remote-cert-tls server
tls-version-min 1.2
reneg-sec 604800
tun-mtu 1420
verb 3
push-peer-info
setenv opt block-outside-dns
<ca>
{CA}</ca>
<cert>
{CERT}</cert>
<key>
{KEY}</key>
<tls-crypt-v2>
{V2}</tls-crypt-v2>
## -----BEGIN RSA SIGNATURE-----
## DIGEST:sha256
## c3ludGhldGlj
## -----END RSA SIGNATURE-----
`
	openVPNVPNGate = `###############################################################################
# OpenVPN 2.0 Sample Configuration File
# for PacketiX VPN / SoftEther VPN Server
###############################################################################
dev tun
proto udp
remote 198.51.100.7 1195
;http-proxy-retry
;http-proxy [proxy server] [proxy port]
cipher AES-128-CBC
auth SHA1
resolv-retry infinite
nobind
persist-key
persist-tun
client
verb 3
#auth-user-pass
<ca>
{CA}</ca>
<cert>
{CERT}</cert>
<key>
{KEY}</key>
`
	openVPNProton = `client
dev tun
proto udp
remote node-01.vpn.example.org 80
remote node-01.vpn.example.org 51820
remote-random
resolv-retry infinite
nobind
cipher AES-256-GCM
setenv CLIENT_CERT 0
tun-mtu 1500
mssfix 0
persist-key
persist-tun
reneg-sec 0
remote-cert-tls server
auth-user-pass
pull
fast-io
script-security 2
up /etc/openvpn/update-resolv-conf
down /etc/openvpn/update-resolv-conf
ping 15
ping-restart 0
<ca>
{CA}</ca>
<tls-crypt>
{TA}</tls-crypt>
`
	openVPNAngristan = `client
proto udp6
explicit-exit-notify
remote 2001:db8::10 1194
dev tun
resolv-retry infinite
nobind
persist-key
persist-tun
remote-cert-tls server
verify-x509-name server_c3ludGhldGlj name
auth SHA256
auth-nocache
cipher AES-128-GCM
data-ciphers AES-128-GCM:?CHACHA20-POLY1305:?BF-CBC
tls-client
tls-version-min 1.2
tls-cipher TLS-ECDHE-ECDSA-WITH-AES-128-GCM-SHA256
tls-ciphersuites TLS_AES_128_GCM_SHA256
ignore-unknown-option block-outside-dns
setenv opt block-outside-dns # Prevent Windows 10 DNS leak
verb 3
<ca>
{CA}</ca>
<cert>
{CERT}</cert>
<key>
{KEY}</key>
<tls-crypt>
{TA}</tls-crypt>
`
	openVPNNyr = `client
dev tun
proto tcp
remote 203.0.113.5 443
resolv-retry infinite
nobind
persist-key
persist-tun
remote-cert-tls server
auth SHA512
ignore-unknown-option block-outside-dns
block-outside-dns
verb 3
<ca>
{CA}</ca>
<cert>
{CERT}</cert>
<key>
{KEY}</key>
key-direction 1
<tls-auth>
{TA}</tls-auth>
`
)

func convertOpenVPN(t *testing.T, source, username, password string) (map[string]any, *config.Config, string) {
	t.Helper()
	out, err := ConvertOpenVPN(source, username, password)
	if err != nil {
		t.Fatal(err)
	}
	raw, err := config.UnmarshalRawConfig([]byte(out))
	if err != nil {
		t.Fatal(err)
	}
	cfg := parseCore(t, out)
	proxy := cfg.Proxies[openVPNName]
	if proxy == nil || proxy.Type() != C.OpenVPN {
		t.Fatal("the core did not build an OpenVPN outbound")
	}
	t.Cleanup(func() { proxy.Close() })
	if got := members(t, cfg, wireGuardGroup); !reflect.DeepEqual(got, []string{"OpenVPN(OpenVPN)"}) {
		t.Fatalf("%s: %v, want only the OpenVPN node", wireGuardGroup, got)
	}
	last := cfg.Rules[len(cfg.Rules)-1]
	if last.RuleType() != C.MATCH || last.Adapter() != wireGuardGroup {
		t.Fatal("the profile must end with a catch-all to the node's group")
	}
	return raw.Proxy[0], cfg, out
}

func defaultCiphers(extra ...string) []any {
	list := []any{"AES-256-GCM", "AES-128-GCM", "CHACHA20-POLY1305"}
	for _, cipher := range extra {
		list = append(list, cipher)
	}
	return list
}

func TestOpenVPNProfileSources(t *testing.T) {
	keys := newOpenVPNKeys(t)
	for _, tc := range []struct {
		name, source, username, password string
		want                             map[string]any
		bootstrap                        bool
	}{
		{"Access Server", openVPNAccessServer, "", "", map[string]any{
			"server": "vpn.example.net", "port": 443, "proto": "tcp", "mtu": 1420,
			"cert": keys.cert, "key": keys.key, "tls-crypt-v2": keys.v2,
			"data-ciphers": defaultCiphers(),
			"remotes": []any{
				map[string]any{"server": "vpn.example.net", "port": 1194, "proto": "udp"},
				map[string]any{"server": "192.0.2.10", "port": 1194, "proto": "udp"},
			},
		}, true},
		{"VPN Gate", openVPNVPNGate, "", "", map[string]any{
			"server": "198.51.100.7", "port": 1195, "proto": "udp", "cert": keys.cert, "key": keys.key,
			"cipher": "AES-128-CBC", "auth": "SHA1", "data-ciphers": defaultCiphers("AES-128-CBC"),
		}, false},
		{"ProtonVPN", openVPNProton, "synthetic-user+pmp", "synthetic password", map[string]any{
			"server": "node-01.vpn.example.org", "port": 80, "proto": "udp", "mtu": 1500, "ping": 15,
			"username": "synthetic-user+pmp", "password": "synthetic password", "tls-crypt": keys.static,
			"cipher": "AES-256-GCM", "data-ciphers": defaultCiphers(),
			"remotes": []any{map[string]any{"server": "node-01.vpn.example.org", "port": 51820, "proto": "udp"}},
		}, true},
		{"angristan", openVPNAngristan, "", "", map[string]any{
			"server": "2001:db8::10", "port": 1194, "proto": "udp", "cert": keys.cert, "key": keys.key,
			"verify-x509-name": "server_c3ludGhldGlj", "verify-x509-type": "name",
			"tls-crypt": keys.static, "cipher": "AES-128-GCM", "auth": "SHA256",
			"data-ciphers": []any{"AES-128-GCM", "CHACHA20-POLY1305"},
		}, false},
		{"Nyr", openVPNNyr, "", "", map[string]any{
			"server": "203.0.113.5", "port": 443, "proto": "tcp", "cert": keys.cert, "key": keys.key,
			"tls-auth": keys.static, "key-direction": "1", "auth": "SHA512", "data-ciphers": defaultCiphers(),
		}, false},
	} {
		t.Run(tc.name, func(t *testing.T) {
			proxy, cfg, _ := convertOpenVPN(t, keys.fill(tc.source), tc.username, tc.password)
			want := map[string]any{"name": "OpenVPN", "type": "openvpn", "dev": "tun", "ca": keys.ca, "ping": 10, "ping-restart": 120,
				"handshake-timeout": 15, "auth": "SHA1"}
			for key, value := range tc.want {
				want[key] = value
			}
			if tc.name == "ProtonVPN" {
				delete(want, "ping-restart") // ping-restart 0 turns the restart off.
			}
			if !reflect.DeepEqual(proxy, want) {
				for key := range mergeKeys(proxy, want) {
					if !reflect.DeepEqual(proxy[key], want[key]) {
						t.Errorf("%s: got %v, want %v", key, proxy[key], want[key])
					}
				}
				t.FailNow()
			}
			if got := len(cfg.DNS.ProxyServerNameserver) == 1 && cfg.DNS.ProxyServerNameserver[0].Net == "system"; got != tc.bootstrap {
				t.Fatalf("system bootstrap resolver %t, want %t", got, tc.bootstrap)
			}
			assertWireGuardDNS(t, cfg, openVPNName, "1.0.0.1:53", "[2606:4700:4700::1001]:53")
		})
	}
}

// A hostname in any remote, not only the first, needs the system resolver to start the tunnel.
func TestOpenVPNBootstrapForAnyHostnameRemote(t *testing.T) {
	keys := newOpenVPNKeys(t)
	for _, tc := range []struct {
		remotes   string
		bootstrap bool
	}{
		{"remote 192.0.2.1\nremote 2001:db8::1", false},
		{"remote 192.0.2.1\nremote vpn.example.net", true},
	} {
		_, cfg, _ := convertOpenVPN(t, keys.fill("client\ndev tun\n"+tc.remotes+"\n<ca>\n{CA}</ca>\n<cert>\n{CERT}</cert>\n<key>\n{KEY}</key>\n"), "", "")
		if got := len(cfg.DNS.ProxyServerNameserver) == 1 && cfg.DNS.ProxyServerNameserver[0].Net == "system"; got != tc.bootstrap {
			t.Errorf("%q: system bootstrap resolver %t, want %t", tc.remotes, got, tc.bootstrap)
		}
	}
}

func mergeKeys(maps ...map[string]any) map[string]bool {
	keys := map[string]bool{}
	for _, m := range maps {
		for key := range m {
			keys[key] = true
		}
	}
	return keys
}

func TestOpenVPNTemplateRoundTrip(t *testing.T) {
	keys := newOpenVPNKeys(t)
	_, _, out := convertOpenVPN(t, keys.fill(openVPNAccessServer), "", "")
	templated, cfg := withTemplate(t, out)
	defer cfg.Proxies[openVPNName].Close()
	if got := members(t, cfg, mainGroup); !reflect.DeepEqual(got, []string{autoGroup + "(Fallback)", "OpenVPN(OpenVPN)"}) {
		t.Fatalf("%s: %v, want the OpenVPN node", mainGroup, got)
	}
	if !strings.Contains(templated, strings.Split(keys.key, "\n")[1]) {
		t.Fatal("the template lost the client key")
	}
}

func TestOpenVPNOptions(t *testing.T) {
	keys := newOpenVPNKeys(t)
	base := "client\ndev tun\nremote vpn.example.net\n<ca>\n{CA}</ca>\n<cert>\n{CERT}</cert>\n<key>\n{KEY}</key>\n"
	defaultDNS := []string{"1.0.0.1:53", "[2606:4700:4700::1001]:53"}
	for _, tc := range []struct {
		name, lines string
		want        map[string]any
		absent      []string
		dns         []string
		rejectIPv6  bool
	}{
		{"comp-lzo no frames packets", "comp-lzo no", map[string]any{"comp-lzo": "yes"}, nil, nil, false},
		{"compress stub-v2 adds no framing", "compress stub-v2", nil, []string{"comp-lzo"}, nil, false},
		{"keepalive", "keepalive 20 60", map[string]any{"ping": 20, "ping-restart": 60}, nil, nil, false},
		{"restart off", "ping-restart 0", nil, []string{"ping", "ping-restart"}, nil, false},
		{"transition window", "tran-window 0", map[string]any{"tran-window": 0}, nil, nil, false},
		{"default port and proto", "port 443\nproto tcp4-client", map[string]any{"port": 443, "proto": "tcp"}, nil, nil, false},
		{"legacy cipher with fallback", "cipher aes-256-cbc\ndata-ciphers-fallback AES-256-CBC", map[string]any{
			"cipher": "AES-256-CBC", "data-ciphers-fallback": "AES-256-CBC", "data-ciphers": defaultCiphers("AES-256-CBC"),
		}, nil, nil, false},
		{"ncp-ciphers alias", "ncp-ciphers AES-256-GCM:AES-256-GCM", map[string]any{"data-ciphers": []any{"AES-256-GCM"}}, nil, nil, false},
		{"tls-auth with inline direction", "tls-auth [inline] 0\n<tls-auth>\n{TA}</tls-auth>", map[string]any{"tls-auth": keys.static, "key-direction": "0"}, nil, nil, false},
		{"tls-auth without direction", "<tls-auth>\n{TA}</tls-auth>", map[string]any{"tls-auth": keys.static}, []string{"key-direction"}, nil, false},
		{"quotes, comments and dashes", "--remote-cert-tls 'server' ; comment\nauth \"SHA384\" # comment", map[string]any{"auth": "SHA384"}, nil, nil, false},
		{"ignore-unknown-option", "ignore-unknown-option synthetic-option other-option\nsynthetic-option on", nil, nil, nil, false},
		{"setenv opt", "setenv opt synthetic-option on\nsetenv opt tun-mtu 1400", map[string]any{"mtu": 1400}, nil, nil, false},
		{"extra-certs join the chain", "<extra-certs>\n{CA}</extra-certs>", map[string]any{"cert": keys.cert + keys.ca}, nil, nil, false},
		{"inline credentials with a certificate", "auth-user-pass\n<auth-user-pass>\ninline-user\ninline-pass\n</auth-user-pass>", map[string]any{
			"username": "inline-user", "password": "inline-pass",
		}, nil, nil, false},
		{"pushed-style DNS", "dhcp-option DNS 10.8.0.1\ndhcp-option DNS6 2001:db8::53\ndhcp-option DOMAIN corp.example", nil, nil,
			[]string{"10.8.0.1:53", "[2001:db8::53]:53"}, false},
		{"block-ipv6", "block-ipv6\ndhcp-option DNS 2001:db8::53\ndhcp-option DNS 10.8.0.1", nil, nil, []string{"10.8.0.1:53"}, true},
		{"udp4 with a hostname", "proto udp4", map[string]any{"proto": "udp"}, nil, nil, false},
		{"remotes in file order", "port 1195\nremote 192.0.2.1 443 tcp\nremote 2001:db8::1", map[string]any{
			"server": "vpn.example.net", "port": 1195, "proto": "udp", "handshake-timeout": 15, "remotes": []any{
				map[string]any{"server": "192.0.2.1", "port": 443, "proto": "tcp"},
				map[string]any{"server": "2001:db8::1", "port": 1195, "proto": "udp"},
			},
		}, nil, nil, false},
		{"verify-x509-name subject by default", "verify-x509-name 'C=US, O=Org, CN=srv'", map[string]any{
			"verify-x509-name": "C=US, O=Org, CN=srv", "verify-x509-type": "subject",
		}, nil, nil, false},
		{"verify-x509-name name-prefix", "verify-x509-name srv- name-prefix", map[string]any{
			"verify-x509-name": "srv-", "verify-x509-type": "name-prefix",
		}, nil, nil, false},
		{"one remote", "", nil, []string{"remotes", "verify-x509-name", "verify-x509-type"}, nil, false},
	} {
		t.Run(tc.name, func(t *testing.T) {
			proxy, cfg, _ := convertOpenVPN(t, keys.fill(base+tc.lines+"\n"), "unused-user", "unused-pass")
			for key, value := range tc.want {
				if !reflect.DeepEqual(proxy[key], value) {
					t.Errorf("%s: got %v, want %v", key, proxy[key], value)
				}
			}
			for _, key := range tc.absent {
				if _, present := proxy[key]; present {
					t.Errorf("%s must be absent", key)
				}
			}
			if tc.want["username"] == nil && proxy["username"] != nil {
				t.Error("credentials reached a file without auth-user-pass")
			}
			dns := tc.dns
			if dns == nil {
				dns = defaultDNS
			}
			assertWireGuardDNS(t, cfg, openVPNName, dns...)
			if rejects := len(cfg.Rules) == 2 && cfg.Rules[0].Adapter() == "REJECT" && cfg.Rules[0].Payload() == "::/0"; rejects != tc.rejectIPv6 || len(cfg.Rules) > 2 {
				t.Fatalf("IPv6 reject rule %t, want %t", rejects, tc.rejectIPv6)
			}
		})
	}
}

func TestOpenVPNCredentials(t *testing.T) {
	keys := newOpenVPNKeys(t)
	source := keys.fill(openVPNProton)
	for _, username := range []string{"", "  "} {
		out, err := ConvertOpenVPN(source, username, "synthetic password")
		if !errors.Is(err, ErrOpenVPNCredentials) || out != "" {
			t.Fatalf("username %q: got %v, want ErrOpenVPNCredentials", username, err)
		}
	}
	inline := strings.Replace(source, "auth-user-pass\n", "<auth-user-pass>\ninline-user\n\n</auth-user-pass>\n", 1)
	proxy, _, _ := convertOpenVPN(t, inline, "given-user", "given-pass")
	if proxy["username"] != "inline-user" || proxy["password"] != "" {
		t.Fatal("the inline block must win over the given credentials")
	}
}

func TestOpenVPNRejectsUnsupportedAndMalformedFiles(t *testing.T) {
	keys := newOpenVPNKeys(t)
	source := keys.fill(openVPNVPNGate)
	const marker = "synthetic-private-input"
	encrypted := string(pem.EncodeToMemory(&pem.Block{Type: "ENCRYPTED PRIVATE KEY", Bytes: []byte(marker)}))
	legacyEncrypted := strings.Replace(keys.key, "-----BEGIN PRIVATE KEY-----\n", "-----BEGIN PRIVATE KEY-----\nProc-Type: 4,ENCRYPTED\nDEK-Info: AES-256-CBC,00\n\n", 1)
	for _, tc := range []struct{ name, old, replacement, message string }{
		{"not OpenVPN", source, "ss://" + marker, "unsupported OpenVPN directive"},
		{"server file", "client\n", "server 10.8.0.0 255.255.255.0\n", "server file"},
		{"server proto", "proto udp", "proto tcp-server", "server file"},
		{"server dh block", "<ca>", "<dh>\n" + marker + "\n</dh>\n<ca>", "server file"},
		{"no client line", "client\n", "", "client line"},
		{"dev tap", "dev tun", "dev tap", "dev tap"},
		{"dev-type tap", "dev tun", "dev tun\ndev-type tap0", "dev tap"},
		{"dev null", "dev tun", "dev null", "only dev tun"},
		{"no dev", "dev tun\n", "", "dev tun"},
		{"unknown proto", "proto udp", "proto " + marker, "proto must be"},
		{"no remote", "remote 198.51.100.7 1195\n", "", "remote server"},
		{"bad remote host", "198.51.100.7 1195", marker + "! 1195", "remote must be"},
		{"bad remote port", "198.51.100.7 1195", "198.51.100.7 0", "remote port"},
		{"bad global port", "proto udp", "proto udp\nport 70000", "port must be"},
		{"proto family differs", "proto udp", "proto udp6", "IP families"},
		{"external ca", "<ca>\n", "ca " + marker + ".crt\n<ca>\n", "must be inline"},
		{"external tls-auth", "<ca>\n", "tls-auth ta.key 1\n<ca>\n", "must be inline"},
		{"external credentials", "#auth-user-pass", "auth-user-pass " + marker, "must be inline"},
		{"named block missing", "<ca>\n", "tls-crypt [inline]\n<ca>\n", "needs its inline block"},
		{"pkcs12 directive", "nobind", "pkcs12 " + marker, "PKCS#12"},
		{"pkcs12 block", "<ca>", "<pkcs12>\n" + marker + "\n</pkcs12>\n<ca>", "PKCS#12"},
		{"encrypted key", keys.key, encrypted, "encrypted"},
		{"legacy encrypted key", keys.key, legacyEncrypted, "encrypted"},
		{"askpass", "nobind", "askpass", "encrypted"},
		{"static-challenge", "#auth-user-pass", "auth-user-pass\nstatic-challenge \"Enter code\" 1", "static-challenge"},
		{"http proxy", ";http-proxy-retry", "http-proxy 192.0.2.80 8080", "proxy"},
		{"socks proxy", ";http-proxy-retry", "socks-proxy 192.0.2.80 1080", "proxy"},
		{"proxy credentials", "<ca>", "<http-proxy-user-pass>\n" + marker + "\n</http-proxy-user-pass>\n<ca>", "proxy"},
		{"fragment", "nobind", "fragment 1300", "fragment"},
		{"compress lz4-v2", "nobind", "compress lz4-v2", "compression"},
		{"compress stub", "nobind", "compress", "compression"},
		{"route-nopull", "nobind", "route-nopull", "selective routes"},
		{"net_gateway exclusion", "nobind", "route 192.0.2.0 255.255.255.0 net_gateway", "selective routes"},
		{"pull-filter", "nobind", "pull-filter ignore redirect-gateway", "selective routes"},
		{"peer-fingerprint", "nobind", "peer-fingerprint " + marker, "peer-fingerprint"},
		{"verify-x509-name type", "nobind", "verify-x509-name srv " + marker, "verify-x509-name type"},
		{"verify-x509-name arguments", "nobind", "verify-x509-name srv name " + marker, "arguments"},
		{"unknown directive", "nobind", marker + " on", "unsupported OpenVPN directive"},
		{"unknown block", "<ca>", "<connection>\nremote 192.0.2.1\n</connection>\n<ca>", "unsupported inline block"},
		{"malformed block tag", "<ca>", "<" + marker + " x>\n<ca>", "inline block in the form"},
		{"unclosed block", "</key>\n", "", "not closed"},
		{"missing ca", keys.ca, "", "PEM certificates"},
		{"no ca", "<ca>\n" + keys.ca + "</ca>\n", "", "<ca> block"},
		{"cert without key", "<key>\n" + keys.key + "</key>\n", "", "set together"},
		{"key of another certificate", keys.key, keys.otherKey, "matching"},
		{"no credentials or certificate", "<cert>\n" + keys.cert + "</cert>\n<key>\n" + keys.key + "</key>\n", "", "or auth-user-pass"},
		{"one-line inline credentials", "<ca>", "<auth-user-pass>\n" + marker + "\n</auth-user-pass>\n<ca>", "username line and a password line"},
		{"unsupported cipher", "AES-128-CBC", "BF-CBC", "unsupported cipher"},
		{"no supported data cipher", "nobind", "data-ciphers BF-CBC:" + marker, "no supported cipher"},
		{"unsupported auth", "auth SHA1", "auth none", "unsupported auth"},
		{"two TLS wrappers", "<ca>", "<tls-auth>\n" + keys.static + "</tls-auth>\n<tls-crypt>\n" + keys.static + "</tls-crypt>\n<ca>", "use one of"},
		{"bad tls-auth key", "<ca>", "<tls-auth>\n" + marker + "\n</tls-auth>\n<ca>", "<tls-auth> must hold"},
		{"bad tls-crypt-v2 key", "<ca>", "<tls-crypt-v2>\n" + keys.static + "</tls-crypt-v2>\n<ca>", "<tls-crypt-v2> must hold"},
		{"bad key-direction", "nobind", "key-direction 2", "key-direction"},
		{"TLS 1.3 minimum", "nobind", "tls-version-min 1.3 or-highest", "above 1.2"},
		{"remote-cert-tls client", "nobind", "remote-cert-tls client", "remote-cert-tls"},
		{"small tun-mtu", "nobind", "tun-mtu 20", "tun-mtu"},
		{"keepalive arguments", "nobind", "keepalive 10", "wrong number of arguments"},
		{"negative ping", "nobind", "ping -1", "ping must be"},
		{"bad DNS", "nobind", "dhcp-option DNS " + marker, "dhcp-option DNS"},
		{"block-ipv6 with IPv6 DNS only", "nobind", "block-ipv6\ndhcp-option DNS 2001:db8::53", "IPv4 server"},
		{"unclosed quote", "nobind", "setenv X \"" + marker, "unclosed quote"},
	} {
		t.Run(tc.name, func(t *testing.T) {
			if !strings.Contains(source, tc.old) {
				t.Fatal("the fixture lacks the text to replace")
			}
			out, err := ConvertOpenVPN(strings.Replace(source, tc.old, tc.replacement, 1), "", "")
			if err == nil || out != "" {
				t.Fatal("expected rejection with an empty result")
			}
			for _, sensitive := range []string{marker, "198.51.100.7", keys.ca[30:60], keys.key[30:60], keys.static[80:112]} {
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
