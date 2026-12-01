package redact

import "testing"

func TestLinksHideSecrets(t *testing.T) {
	cases := map[string]string{
		`Get "https://panel.example/api/sub/TOKEN?key=SECRET": EOF`: `Get "https://panel.example/…": EOF`,
		`"https://user:pw@cdn.example:8443/s/TOKEN"`:                `"https://cdn.example:8443/…"`,
		`  - https://dns.nextdns.io/abc123`:                         `  - https://dns.nextdns.io/…`,
		`vless://uuid@node.example:443?security=reality#name`:       `vless://node.example:443/…`,
		`  - https://dns.example?token=a@leak`:                      `  - https://dns.example/…`,
		`https://u@dns.example?id=x@leak#y@z`:                       `https://dns.example/…`,
		`  - tls://1.1.1.1:853`:                                     `  - tls://1.1.1.1:853`,
		`[TCP] 172.19.0.1:40000 --> example.com:443`:                `[TCP] 172.19.0.1:40000 --> example.com:443`,
	}
	for in, want := range cases {
		if got := Links(in); got != want {
			t.Errorf("%q: got %q, want %q", in, got, want)
		}
	}
}
