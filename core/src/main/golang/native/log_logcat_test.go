package main

import (
	"testing"

	"github.com/metacubex/mihomo/log"
)

func TestLogcatForwarded(t *testing.T) {
	conn := "[TCP] 172.19.0.1:40000 --> example.com:443 match Match using PROXY[node]"
	cases := []struct {
		level, profile log.LogLevel
		payload        string
		want           bool
	}{
		{log.INFO, log.INFO, conn, false}, // главное: соединения на уровне info в logcat не идут
		{log.WARNING, log.INFO, "warning", true},
		{log.ERROR, log.INFO, "error", true},
		{log.WARNING, log.ERROR, "warning", false}, // уровень профиля действует по-прежнему
		{log.ERROR, log.SILENT, "error", false},
		{log.INFO, log.DEBUG, conn, true}, // «Подробный журнал» — всё, как раньше
		{log.DEBUG, log.DEBUG, "debug", true},
		{log.INFO, log.ERROR, "[APP] Logcat level: error", true},
	}
	for _, c := range cases {
		if got := logcatForwarded(c.level, c.profile, c.payload); got != c.want {
			t.Errorf("level %s, profile %s, %q: got %v, want %v", c.level, c.profile, c.payload, got, c.want)
		}
	}
}

func TestLogcatPayloadHidesLinkSecrets(t *testing.T) {
	cases := map[string]string{
		`[Provider] sub pull error: Get "https://panel.example/api/sub/TOKEN?key=SECRET": EOF`: `[Provider] sub pull error: Get "https://panel.example/…": EOF`,
		`failed to parse Location header "https://user:pw@cdn.example:8443/s/TOKEN": bad`:      `failed to parse Location header "https://cdn.example:8443/…": bad`,
		`[DNS] https://dns.example/dns-query/ID failed: timeout`:                               `[DNS] https://dns.example/… failed: timeout`,
		`vless://uuid@node.example:443?security=reality#name`:                                  `vless://node.example:443/…`,
		`[DNS] tls://1.1.1.1:853 failed: timeout`:                                              `[DNS] tls://1.1.1.1:853 failed: timeout`,
		`[TCP] 172.19.0.1:40000 --> example.com:443 match Match`:                               `[TCP] 172.19.0.1:40000 --> example.com:443 match Match`,
	}
	for in, want := range cases {
		if got := logcatPayload(in); got != want {
			t.Errorf("%q: got %q, want %q", in, got, want)
		}
	}
}
