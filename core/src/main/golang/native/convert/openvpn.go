package convert

import (
	"crypto/tls"
	"crypto/x509"
	"encoding/pem"
	"errors"
	"fmt"
	"net"
	"net/netip"
	"strconv"
	"strings"

	ovpn "github.com/metacubex/mihomo/transport/openvpn"
	"github.com/metacubex/sing/common/metadata"
)

const openVPNName = "OpenVPN"

var errOpenVPNProfile = errors.New("could not build the OpenVPN profile")

// ErrOpenVPNCredentials asks the caller for the username and password of a file with
// auth-user-pass and no inline <auth-user-pass> block. The app matches its text
// (Failure.OPENVPN_CREDENTIALS): change both together.
var ErrOpenVPNCredentials = errors.New("this OpenVPN file needs a username and password")

var errOpenVPNEncrypted = errors.New("the private key is encrypted; export the profile with an unencrypted key")

const (
	errOpenVPNServer      = "line %d: this is an OpenVPN server file; import a client file"
	errOpenVPNExternal    = "line %d: keys and passwords must be inline in the file; files next to the .ovpn are not imported"
	errOpenVPNPKCS12      = "line %d: PKCS#12 is not supported; export the profile with inline <cert> and <key>"
	errOpenVPNProxy       = "line %d: connecting through an HTTP or SOCKS proxy is not supported"
	errOpenVPNRoutes      = "line %d: selective routes are not supported; Ducker sends all traffic through the tunnel"
	errOpenVPNCompression = "line %d: compression is not supported, except comp-lzo and compress stub-v2"
	errOpenVPNArguments   = "line %d: wrong number of arguments"
)

// openVPNDefaultCiphers is OpenVPN 2.6's default data-ciphers. Without a list the core offers
// only `cipher`, and a 2.5+ server refuses a stale `cipher` line that is outside its own list.
// openVPNHandshakeTimeout bounds each remote's attempt, in seconds (D-671 amendment 2).
const openVPNHandshakeTimeout = 15

var openVPNDefaultCiphers = []string{ovpn.CipherAES256GCM, ovpn.CipherAES128GCM, ovpn.CipherChaCha20Poly1305}

// openVPNIgnored are client directives with no effect on a userspace tunnel whose routes and DNS
// Ducker decides: persistence, retries, logging, Windows and desktop settings, scripts, socket
// tuning, TLS suites (Go's TLS 1.2+ defaults apply), and what the core always does itself.
var openVPNIgnored = map[string]bool{
	"nobind": true, "persist-key": true, "persist-tun": true, "persist-remote-ip": true, "persist-local-ip": true,
	"resolv-retry": true, "connect-retry": true, "connect-retry-max": true, "connect-timeout": true,
	"server-poll-timeout": true, "remote-random": true, "remote-random-hostname": true, "float": true,
	"verb": true, "mute": true, "mute-replay-warnings": true, "explicit-exit-notify": true, "ping-timer-rem": true,
	"reneg-sec": true, "reneg-bytes": true, "reneg-pkts": true, "hand-window": true,
	"mssfix": true, "sndbuf": true, "rcvbuf": true, "fast-io": true, "txqueuelen": true,
	"auth-nocache": true, "auth-retry": true, "push-peer-info": true, "allow-compression": true,
	"tls-cipher": true, "tls-ciphersuites": true, "tls-groups": true, "tls-cert-profile": true, "tls-version-max": true,
	"redirect-gateway": true, "redirect-private": true, "block-outside-dns": true, "register-dns": true,
	"ip-win32": true, "route-method": true, "route-delay": true, "route-metric": true, "dev-node": true,
	"windows-driver": true, "disable-dco": true, "tun-ipv6": true, "topology": true,
	"script-security": true, "up": true, "down": true, "user": true, "group": true,
}

var openVPNBlocks = map[string]bool{
	"ca": true, "cert": true, "key": true, "extra-certs": true,
	"tls-auth": true, "tls-crypt": true, "tls-crypt-v2": true, "auth-user-pass": true,
}

type openVPNRemote struct {
	host, port, proto string
	line              int
}

type openVPNEndpoint struct {
	host, proto string
	port        int
}

type openVPNFile struct {
	options   map[string]string // the last value of single-valued directives
	ciphers   []string          // data-ciphers; nil when the file has none
	remotes   []openVPNRemote
	dns       []netip.Addr
	blocks    map[string]string
	named     map[string]int // directives that point at an inline block, by line
	ignore    map[string]bool
	client    bool
	pull      bool
	tlsClient bool
	blockIPv6 bool
	keepalive bool // the file sets keepalive, ping or ping-restart
}

// ConvertOpenVPN builds a standalone mihomo profile from an OpenVPN client file with inline keys.
// username and password are used only for auth-user-pass without an inline block; without them
// that file returns ErrOpenVPNCredentials. Errors contain only fixed labels and line numbers.
func ConvertOpenVPN(content, username, password string) (string, error) {
	file, err := readOpenVPN(content)
	if err != nil {
		return "", err
	}
	endpoints, err := file.endpoints()
	if err != nil {
		return "", err
	}
	// One node tries the remotes in file order (D-671); each attempt has its own timeout.
	endpoint := endpoints[0]
	proxy := map[string]any{
		"name": openVPNName, "type": "openvpn", "server": endpoint.host, "port": endpoint.port,
		"proto": endpoint.proto, "dev": "tun", "handshake-timeout": openVPNHandshakeTimeout,
	}
	if len(endpoints) > 1 {
		var remotes []map[string]any
		for _, e := range endpoints[1:] {
			remotes = append(remotes, map[string]any{"server": e.host, "port": e.port, "proto": e.proto})
		}
		proxy["remotes"] = remotes
	}
	if err := file.keys(proxy); err != nil {
		return "", err
	}
	if err := file.credentials(proxy, username, password); err != nil {
		return "", err
	}
	if proxy["cert"] == nil && proxy["username"] == nil {
		return "", errors.New("the file needs inline <cert> and <key>, or auth-user-pass")
	}

	cipher := file.options["cipher"]
	ciphers := file.ciphers
	if ciphers == nil {
		ciphers = append([]string(nil), openVPNDefaultCiphers...)
		if cipher != "" && !contains(ciphers, cipher) {
			ciphers = append(ciphers, cipher)
		}
	}
	proxy["data-ciphers"] = ciphers
	// OpenVPN reads a missing auth as SHA1 (openvpn(8) --auth); the core's default, SHA256, fails tls-auth and
	// CBC packets against a server that follows the file (F-827).
	proxy["auth"] = ovpn.AuthSHA1
	for _, key := range []string{"cipher", "data-ciphers-fallback", "auth", "comp-lzo"} {
		if value := file.options[key]; value != "" {
			proxy[key] = value
		}
	}
	ping, restart := file.options["ping"], file.options["ping-restart"]
	if !file.keepalive {
		// The core ignores pushed ping settings, so the usual server values become the default.
		ping, restart = "10", "120"
	}
	for _, key := range []string{"verify-x509-name", "verify-x509-type"} {
		if value := file.options[key]; value != "" {
			proxy[key] = value
		}
	}
	for key, value := range map[string]string{"ping": ping, "ping-restart": restart, "mtu": file.options["tun-mtu"]} {
		if number, _ := strconv.Atoi(value); number > 0 {
			proxy[key] = number
		}
	}
	if value := file.options["tran-window"]; value != "" {
		proxy["tran-window"], _ = strconv.Atoi(value)
	}

	servers := file.dns
	if len(servers) == 0 {
		servers = []netip.Addr{netip.MustParseAddr("1.0.0.1"), netip.MustParseAddr("2606:4700:4700::1001")}
	}
	var nameservers, rules []string
	for _, addr := range servers {
		if addr.Is6() && file.blockIPv6 {
			continue
		}
		nameservers = append(nameservers, "udp://"+net.JoinHostPort(addr.String(), "53")+"#"+openVPNName)
	}
	if len(nameservers) == 0 {
		return "", errors.New("dhcp-option DNS needs an IPv4 server when block-ipv6 is set")
	}
	if file.blockIPv6 {
		rules = append(rules, "IP-CIDR6,::/0,REJECT,no-resolve")
	}
	return nativeProfile(proxy, nameservers, rules, errOpenVPNProfile)
}

func readOpenVPN(content string) (*openVPNFile, error) {
	file := &openVPNFile{
		options: map[string]string{}, blocks: map[string]string{}, named: map[string]int{}, ignore: map[string]bool{},
	}
	var block string
	var body []string
	for index, line := range strings.Split(strings.TrimPrefix(content, "\ufeff"), "\n") {
		number := index + 1
		line = strings.TrimSpace(line)
		if block != "" {
			if line == "</"+block+">" {
				file.blocks[block] = strings.Join(body, "\n") + "\n"
				block, body = "", nil
			} else {
				body = append(body, line)
			}
			continue
		}
		if line == "" || line[0] == '#' || line[0] == ';' {
			continue
		}
		if tag, found := strings.CutPrefix(line, "<"); found {
			tag, found = strings.CutSuffix(tag, ">")
			switch {
			case !found || tag == "" || strings.ContainsAny(tag, "<>/ \t"):
				return nil, fmt.Errorf("line %d: expected an inline block in the form <name>", number)
			case tag == "pkcs12":
				return nil, fmt.Errorf(errOpenVPNPKCS12, number)
			case tag == "http-proxy-user-pass":
				return nil, fmt.Errorf(errOpenVPNProxy, number)
			case tag == "dh":
				return nil, fmt.Errorf(errOpenVPNServer, number)
			case !openVPNBlocks[tag]:
				return nil, fmt.Errorf("line %d: unsupported inline block; Ducker imports <ca>, <cert>, <key>, <extra-certs>, <tls-auth>, <tls-crypt>, <tls-crypt-v2> and <auth-user-pass>", number)
			}
			block = tag
			continue
		}
		args, err := openVPNArgs(line)
		if err != nil {
			return nil, fmt.Errorf("line %d: %w", number, err)
		}
		if err := file.directive(number, args, false); err != nil {
			return nil, err
		}
	}
	if block != "" {
		return nil, fmt.Errorf("inline <%s> block is not closed", block)
	}
	if !file.client && !(file.tlsClient && file.pull) {
		return nil, errors.New("expected an OpenVPN client file with a client line")
	}
	if file.options["dev"] == "" {
		return nil, errors.New("the file needs dev tun")
	}
	if len(file.remotes) == 0 {
		return nil, errors.New("the file needs a remote server")
	}
	return file, nil
}

// openVPNArgs splits a line as OpenVPN does: words separated by spaces, double or single
// quotes, backslash escapes outside single quotes, and a comment from an unquoted # or ;
// that starts a word.
func openVPNArgs(line string) ([]string, error) {
	var args []string
	var word strings.Builder
	var quote rune
	inWord, escaped := false, false
scan:
	for _, c := range line {
		switch {
		case escaped:
			word.WriteRune(c)
			escaped = false
		case c == '\\' && quote != '\'':
			escaped, inWord = true, true
		case quote != 0:
			if c == quote {
				quote = 0
			} else {
				word.WriteRune(c)
			}
		case c == '"' || c == '\'':
			quote, inWord = c, true
		case c == ' ' || c == '\t':
			if inWord {
				args = append(args, word.String())
				word.Reset()
				inWord = false
			}
		case (c == '#' || c == ';') && !inWord:
			break scan
		default:
			word.WriteRune(c)
			inWord = true
		}
	}
	if quote != 0 || escaped {
		return nil, errors.New("unclosed quote or trailing backslash")
	}
	if inWord {
		args = append(args, word.String())
	}
	return args, nil
}

// directive applies one line. optional comes from `setenv opt`: OpenVPN skips such a line when
// it does not know the directive, and applies it otherwise.
func (f *openVPNFile) directive(number int, args []string, optional bool) error {
	name, params := strings.TrimPrefix(args[0], "--"), args[1:]
	need := func(min, max int) error {
		if len(params) < min || len(params) > max {
			return fmt.Errorf(errOpenVPNArguments, number)
		}
		return nil
	}
	if openVPNIgnored[name] {
		return nil
	}
	switch name {
	case "client", "tls-client", "pull", "block-ipv6":
		if err := need(0, 0); err != nil {
			return err
		}
		switch name {
		case "client":
			f.client = true
		case "tls-client":
			f.tlsClient = true
		case "pull":
			f.pull = true
		default:
			f.blockIPv6 = true
		}
	case "dev", "dev-type":
		if err := need(1, 1); err != nil {
			return err
		}
		switch value := strings.ToLower(params[0]); {
		case strings.HasPrefix(value, "tap"):
			return fmt.Errorf("line %d: only dev tun is supported; dev tap (bridged mode) is not", number)
		case name == "dev" && strings.HasPrefix(value, "tun") || name == "dev-type" && value == "tun":
			f.options[name] = "tun"
		default:
			return fmt.Errorf("line %d: only dev tun is supported", number)
		}
	case "proto":
		if err := need(1, 1); err != nil {
			return err
		}
		if err := openVPNCheckProto(number, params[0]); err != nil {
			return err
		}
		f.options["proto"] = params[0]
	case "port", "rport":
		if err := need(1, 1); err != nil {
			return err
		}
		if _, ok := openVPNPort(params[0]); !ok {
			return fmt.Errorf("line %d: port must be between 1 and 65535", number)
		}
		f.options["port"] = params[0]
	case "remote":
		if err := need(1, 3); err != nil {
			return err
		}
		remote := openVPNRemote{host: params[0], line: number}
		if addr, err := netip.ParseAddr(remote.host); err == nil {
			if addr.IsUnspecified() || addr.IsMulticast() || addr.Zone() != "" || addr.Is4In6() {
				return fmt.Errorf("line %d: remote must be a hostname or a unicast IP address", number)
			}
		} else if !metadata.IsDomainName(remote.host) || remote.host == "." {
			return fmt.Errorf("line %d: remote must be a hostname or a unicast IP address", number)
		}
		if len(params) > 1 {
			if _, ok := openVPNPort(params[1]); !ok {
				return fmt.Errorf("line %d: remote port must be between 1 and 65535", number)
			}
			remote.port = params[1]
		}
		if len(params) > 2 {
			if err := openVPNCheckProto(number, params[2]); err != nil {
				return err
			}
			remote.proto = params[2]
		}
		f.remotes = append(f.remotes, remote)
	case "cipher", "data-ciphers-fallback":
		if err := need(1, 1); err != nil {
			return err
		}
		cipher, ok := openVPNCipher(params[0])
		if !ok {
			return fmt.Errorf("line %d: unsupported cipher; use AES-128/192/256-GCM, AES-128/192/256-CBC or CHACHA20-POLY1305", number)
		}
		f.options[name] = cipher
	case "data-ciphers", "ncp-ciphers":
		if err := need(1, 1); err != nil {
			return err
		}
		// Unsupported entries leave the offer: the server cannot pick a cipher the core lacks.
		f.ciphers = []string{}
		for _, item := range strings.Split(params[0], ":") {
			if cipher, ok := openVPNCipher(strings.TrimPrefix(item, "?")); ok && !contains(f.ciphers, cipher) {
				f.ciphers = append(f.ciphers, cipher)
			}
		}
		if len(f.ciphers) == 0 {
			return fmt.Errorf("line %d: data-ciphers has no supported cipher; use AES-GCM, AES-CBC or CHACHA20-POLY1305", number)
		}
	case "auth":
		if err := need(1, 1); err != nil {
			return err
		}
		auth := strings.ToUpper(params[0])
		if auth == "SHA-1" {
			auth = ovpn.AuthSHA1
		}
		switch auth {
		case ovpn.AuthMD5, ovpn.AuthSHA1, ovpn.AuthSHA256, ovpn.AuthSHA384, ovpn.AuthSHA512:
			f.options["auth"] = auth
		default:
			return fmt.Errorf("line %d: unsupported auth digest; use SHA1, SHA256, SHA384, SHA512 or MD5", number)
		}
	case "comp-lzo":
		if err := need(0, 1); err != nil {
			return err
		}
		// Every comp-lzo value, "no" included, frames packets with the 0xFA header (F-822).
		f.options["comp-lzo"] = ovpn.CompLzoYes
	case "compress":
		// stub-v2 adds nothing before an IP packet (F-822); other forms need framing the core lacks.
		if len(params) != 1 || params[0] != "stub-v2" {
			return fmt.Errorf(errOpenVPNCompression, number)
		}
	case "ca", "cert", "key", "extra-certs", "tls-auth", "tls-crypt", "tls-crypt-v2":
		if err := need(1, 2); err != nil {
			return err
		}
		if params[0] != "[inline]" {
			return fmt.Errorf(errOpenVPNExternal, number)
		}
		if len(params) == 2 {
			if name != "tls-auth" {
				return fmt.Errorf(errOpenVPNArguments, number)
			}
			if err := f.keyDirection(number, params[1]); err != nil {
				return err
			}
		}
		f.named[name] = number
	case "key-direction":
		if err := need(1, 1); err != nil {
			return err
		}
		return f.keyDirection(number, params[0])
	case "auth-user-pass":
		if err := need(0, 1); err != nil {
			return err
		}
		if len(params) == 1 && params[0] != "[inline]" {
			return fmt.Errorf(errOpenVPNExternal, number)
		}
		f.named[name] = number
	case "keepalive":
		if err := need(2, 2); err != nil {
			return err
		}
		f.keepalive = true
		for i, key := range []string{"ping", "ping-restart"} {
			if err := f.seconds(number, key, params[i]); err != nil {
				return err
			}
		}
	case "ping", "ping-restart", "tran-window":
		if err := need(1, 1); err != nil {
			return err
		}
		f.keepalive = f.keepalive || name != "tran-window"
		return f.seconds(number, name, params[0])
	case "tun-mtu":
		if err := need(1, 1); err != nil {
			return err
		}
		if mtu, err := strconv.ParseUint(params[0], 10, 16); err != nil || mtu < 68 {
			return fmt.Errorf("line %d: tun-mtu must be between 68 and 65535", number)
		}
		f.options[name] = params[0]
	case "dhcp-option":
		if err := need(1, 2); err != nil {
			return err
		}
		// DOMAIN, WINS and the rest configure Windows adapters; the profile has no search list.
		if kind := strings.ToUpper(params[0]); kind == "DNS" || kind == "DNS6" {
			var addr netip.Addr
			var err error
			if len(params) == 2 {
				addr, err = netip.ParseAddr(params[1])
			}
			if len(params) != 2 || err != nil || !addr.IsGlobalUnicast() || addr.Is4In6() || addr.Zone() != "" {
				return fmt.Errorf("line %d: dhcp-option DNS must be a unicast IP address", number)
			}
			f.dns = append(f.dns, addr)
		}
	case "remote-cert-tls":
		// The core always requires the serverAuth key usage, which is what "server" checks.
		if len(params) != 1 || params[0] != "server" {
			return fmt.Errorf("line %d: remote-cert-tls must be server", number)
		}
	case "tls-version-min":
		if err := need(1, 2); err != nil {
			return err
		}
		// Go's TLS client already refuses versions below 1.2, but cannot be told to require 1.3.
		if params[0] != "1.0" && params[0] != "1.1" && params[0] != "1.2" {
			return fmt.Errorf("line %d: tls-version-min above 1.2 is not supported", number)
		}
	case "setenv":
		if len(params) >= 2 && params[0] == "opt" {
			return f.directive(number, params[1:], true)
		}
		// Other variables reach only scripts and the Access Server client.
	case "ignore-unknown-option":
		if err := need(1, 1<<16); err != nil {
			return err
		}
		for _, option := range params {
			f.ignore[option] = true
		}
	case "server", "server-ipv6", "server-bridge", "mode", "tls-server", "dh", "push", "ifconfig-pool",
		"client-config-dir", "duplicate-cn", "client-to-client":
		return fmt.Errorf(errOpenVPNServer, number)
	case "pkcs12":
		return fmt.Errorf(errOpenVPNPKCS12, number)
	case "askpass":
		return errOpenVPNEncrypted
	case "static-challenge":
		return fmt.Errorf("line %d: static-challenge (one-time codes at login) is not supported", number)
	case "http-proxy", "http-proxy-option", "http-proxy-retry", "http-proxy-timeout", "socks-proxy", "socks-proxy-retry":
		return fmt.Errorf(errOpenVPNProxy, number)
	case "fragment":
		return fmt.Errorf("line %d: fragment is not supported", number)
	case "route", "route-ipv6", "route-nopull", "pull-filter":
		return fmt.Errorf(errOpenVPNRoutes, number)
	case "peer-fingerprint":
		return fmt.Errorf("line %d: peer-fingerprint is not supported; the server must be checked with <ca>", number)
	case "verify-x509-name":
		// The core checks it on the server certificate as OpenVPN does (D-671, F-825).
		if err := need(1, 2); err != nil {
			return err
		}
		kind := "subject"
		if len(params) == 2 {
			kind = params[1]
		}
		if kind != "subject" && kind != "name" && kind != "name-prefix" {
			return fmt.Errorf("line %d: verify-x509-name type must be subject, name or name-prefix", number)
		}
		f.options[name], f.options["verify-x509-type"] = params[0], kind
	default:
		if optional || f.ignore[name] {
			return nil
		}
		return fmt.Errorf("line %d: unsupported OpenVPN directive; Ducker imports client files with inline keys", number)
	}
	return nil
}

func (f *openVPNFile) keyDirection(number int, value string) error {
	if value != "0" && value != "1" {
		return fmt.Errorf("line %d: key-direction must be 0 or 1", number)
	}
	f.options["key-direction"] = value
	return nil
}

func (f *openVPNFile) seconds(number int, key, value string) error {
	if _, err := strconv.ParseUint(value, 10, 31); err != nil {
		return fmt.Errorf("line %d: %s must be a number of seconds", number, key)
	}
	f.options[key] = value
	return nil
}

// endpoints resolves every remote against the global proto and port, as OpenVPN does after
// reading the whole file.
func (f *openVPNFile) endpoints() ([]openVPNEndpoint, error) {
	endpoints := make([]openVPNEndpoint, 0, len(f.remotes))
	for _, remote := range f.remotes {
		port := remote.port
		if port == "" {
			port = f.options["port"]
		}
		if port == "" {
			port = "1194"
		}
		number, _ := openVPNPort(port)
		proto := remote.proto
		if proto == "" {
			proto = f.options["proto"]
		}
		if proto == "" {
			proto = "udp"
		}
		base, family, _ := openVPNProto(proto)
		// udp6 and the like pin the address family. A literal address already pins it; a
		// hostname keeps the system's choice, which reaches the same server.
		if addr, err := netip.ParseAddr(remote.host); err == nil && (family == 4 && !addr.Is4() || family == 6 && !addr.Is6()) {
			return nil, fmt.Errorf("line %d: the remote address and proto name different IP families", remote.line)
		}
		endpoints = append(endpoints, openVPNEndpoint{host: remote.host, port: number, proto: base})
	}
	return endpoints, nil
}

func (f *openVPNFile) keys(proxy map[string]any) error {
	for name, number := range f.named {
		if name != "auth-user-pass" && f.blocks[name] == "" {
			return fmt.Errorf("line %d: the directive needs its inline block", number)
		}
	}
	ca := f.blocks["ca"]
	if ca == "" {
		return errors.New("the file needs an inline <ca> block")
	}
	if !x509.NewCertPool().AppendCertsFromPEM([]byte(ca)) {
		return errors.New("<ca> must hold PEM certificates")
	}
	proxy["ca"] = ca

	cert, key := f.blocks["cert"], f.blocks["key"]
	if cert != "" || key != "" {
		if cert == "" || key == "" {
			return errors.New("<cert> and <key> must be set together")
		}
		for rest := []byte(key); ; {
			var block *pem.Block
			if block, rest = pem.Decode(rest); block == nil {
				break
			}
			if block.Type == "ENCRYPTED PRIVATE KEY" || strings.Contains(block.Headers["Proc-Type"], "ENCRYPTED") {
				return errOpenVPNEncrypted
			}
		}
		// The client sends <extra-certs> after its own certificate as the chain.
		cert += f.blocks["extra-certs"]
		if _, err := tls.X509KeyPair([]byte(cert), []byte(key)); err != nil {
			return errors.New("<cert> and <key> must be a matching PEM certificate and private key")
		}
		proxy["cert"], proxy["key"] = cert, key
	}

	var wrapping []string
	for _, name := range []string{"tls-auth", "tls-crypt", "tls-crypt-v2"} {
		if f.blocks[name] != "" {
			wrapping = append(wrapping, name)
		}
	}
	if len(wrapping) > 1 {
		return errors.New("use one of <tls-auth>, <tls-crypt> and <tls-crypt-v2>")
	}
	for _, name := range wrapping {
		block := f.blocks[name]
		var err error
		if name == "tls-crypt-v2" {
			_, _, err = ovpn.DecodeTLSCryptV2ClientKey([]byte(block))
		} else {
			_, err = ovpn.DecodeStaticKey([]byte(block))
		}
		if err != nil {
			return fmt.Errorf("<%s> must hold an OpenVPN key", name)
		}
		proxy[name] = block
		if direction := f.options["key-direction"]; name == "tls-auth" && direction != "" {
			proxy["key-direction"] = direction
		}
	}
	return nil
}

func (f *openVPNFile) credentials(proxy map[string]any, username, password string) error {
	block, inline := f.blocks["auth-user-pass"]
	if _, named := f.named["auth-user-pass"]; !named && !inline {
		return nil
	}
	if inline {
		lines := strings.Split(strings.TrimSuffix(block, "\n"), "\n")
		if len(lines) != 2 || lines[0] == "" {
			return errors.New("<auth-user-pass> must hold a username line and a password line")
		}
		username, password = lines[0], lines[1]
	} else if strings.TrimSpace(username) == "" {
		return ErrOpenVPNCredentials
	}
	proxy["username"], proxy["password"] = username, password
	return nil
}

func openVPNCheckProto(number int, value string) error {
	if _, _, ok := openVPNProto(value); ok {
		return nil
	}
	if strings.HasSuffix(strings.ToLower(value), "-server") {
		return fmt.Errorf(errOpenVPNServer, number)
	}
	return fmt.Errorf("line %d: proto must be udp or tcp", number)
}

// openVPNProto returns the core's transport and the IP family a suffix pins (0 for either).
func openVPNProto(value string) (string, int, bool) {
	switch strings.ToLower(value) {
	case "udp":
		return "udp", 0, true
	case "udp4":
		return "udp", 4, true
	case "udp6":
		return "udp", 6, true
	case "tcp", "tcp-client":
		return "tcp", 0, true
	case "tcp4", "tcp4-client":
		return "tcp", 4, true
	case "tcp6", "tcp6-client":
		return "tcp", 6, true
	}
	return "", 0, false
}

func openVPNPort(value string) (int, bool) {
	port, err := strconv.ParseUint(value, 10, 16)
	return int(port), err == nil && port != 0
}

func openVPNCipher(value string) (string, bool) {
	cipher := strings.ToUpper(value)
	switch cipher {
	case ovpn.CipherAESCBC:
		return ovpn.CipherAES128CBC, true
	case ovpn.CipherAES128GCM, ovpn.CipherAES192GCM, ovpn.CipherAES256GCM,
		ovpn.CipherAES128CBC, ovpn.CipherAES192CBC, ovpn.CipherAES256CBC, ovpn.CipherChaCha20Poly1305:
		return cipher, true
	}
	return "", false
}

func contains(list []string, value string) bool {
	for _, item := range list {
		if item == value {
			return true
		}
	}
	return false
}
