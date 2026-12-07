package convert

import (
	"encoding/base64"
	"errors"
	"fmt"
	"net"
	"net/netip"
	"strconv"
	"strings"

	"github.com/metacubex/sing/common/metadata"
	"go.yaml.in/yaml/v3"
)

const wireGuardName = "WireGuard"

// wireGuardGroup holds the single node. In rule mode the core lists only groups, so a profile
// without one shows an empty «Прокси» tab and the first-select-group features find nothing.
const wireGuardGroup = "Сервер"

var errWireGuardProfile = errors.New("could not build the WireGuard or AmneziaWG profile")

// ConvertWireGuard builds a standalone mihomo profile from a single-peer WireGuard or AmneziaWG file.
// Errors contain only fixed field labels and line numbers. The file may contain private keys.
func ConvertWireGuard(content string) (string, error) {
	iface, peer, err := readWireGuard(content)
	if err != nil {
		return "", err
	}

	if !wireGuardKey(iface["privatekey"], false) {
		return "", errors.New("[Interface] PrivateKey must be a nonzero 32-byte WireGuard key in base64")
	}
	if !wireGuardKey(peer["publickey"], false) {
		return "", errors.New("[Peer] PublicKey must be a nonzero 32-byte WireGuard key in base64")
	}
	if key := peer["presharedkey"]; key != "" && !wireGuardKey(key, true) {
		return "", errors.New("[Peer] PresharedKey must be a 32-byte WireGuard key in base64")
	}

	addresses, err := wireGuardAddresses(iface["address"])
	if err != nil {
		return "", err
	}
	has4, has6 := addresses["ip"] != "", addresses["ipv6"] != ""
	allowed, err := wireGuardAllowedIPs(peer["allowedips"], has4, has6)
	if err != nil {
		return "", err
	}
	server, port, err := wireGuardEndpoint(peer["endpoint"])
	if err != nil {
		return "", err
	}
	// The single-peer shorthand derives AllowedIPs from local addresses. An explicit peer
	// carries both defaults even when the file only configures one local address family.
	peerOption := map[string]any{
		"server": server, "port": port, "public-key": peer["publickey"], "allowed-ips": allowed,
	}
	if key := peer["presharedkey"]; key != "" {
		peerOption["pre-shared-key"] = key
	}
	reserved, err := wireGuardReserved(iface["reserved"], peer["reserved"])
	if err != nil {
		return "", err
	}
	if reserved != nil {
		peerOption["reserved"] = reserved
	}
	proxy := map[string]any{
		"type": "wireguard", "private-key": iface["privatekey"],
		"server": server, "port": port,
		"udp": true, "peers": []map[string]any{peerOption},
	}
	for key, address := range addresses {
		proxy[key] = address
	}
	if value := iface["mtu"]; value != "" {
		mtu, err := strconv.ParseUint(value, 10, 16)
		if err != nil || mtu < 68 || has6 && mtu < 1280 {
			return "", errors.New("[Interface] MTU must be between 68 and 65535 for IPv4, or 1280 and 65535 with IPv6")
		}
		proxy["mtu"] = int(mtu)
	}
	if value := peer["persistentkeepalive"]; value != "" {
		if strings.EqualFold(value, "off") {
			value = "0"
		}
		keepalive, err := strconv.ParseUint(value, 10, 16)
		if err != nil {
			return "", errors.New("[Peer] PersistentKeepalive must be between 0 and 65535 seconds")
		}
		proxy["persistent-keepalive"] = int(keepalive)
	}
	mtu, _ := proxy["mtu"].(int)
	amnezia, err := amneziaWGOptions(iface, mtu)
	if err != nil {
		return "", err
	}
	name := wireGuardName
	if amnezia != nil && reserved != nil {
		// The adapter stops writing reserved bytes for AmneziaWG (SetParseReserved(false)).
		return "", errors.New("Reserved is a WARP setting and cannot be combined with AmneziaWG settings")
	}
	if amnezia != nil {
		name = "AmneziaWG"
		proxy["amnezia-wg-option"] = amnezia
	}
	proxy["name"] = name
	nameservers, err := wireGuardDNS(iface["dns"], has4, has6, name)
	if err != nil {
		return "", err
	}
	rules := make([]string, 0, 2)
	if !has4 {
		rules = append(rules, "IP-CIDR,0.0.0.0/0,REJECT,no-resolve")
	}
	if !has6 {
		rules = append(rules, "IP-CIDR6,::/0,REJECT,no-resolve")
	}
	return nativeProfile(proxy, nameservers, rules, errWireGuardProfile)
}

// nativeProfile wraps the node of a native VPN file into a standalone rule-mode profile: rules
// before the catch-all to the node's group, and DNS through the node. failure replaces any
// build error, which could quote the file's keys.
func nativeProfile(proxy map[string]any, nameservers, rules []string, failure error) (string, error) {
	if len(buildable([]map[string]any{proxy})) == 0 {
		return "", failure
	}
	name, server := proxy["name"].(string), proxy["server"].(string)

	// Only server hostnames, OpenVPN's further remotes included, need the underlying resolver to bring
	// up the tunnel.
	dns := map[string]any{
		"enable": true, "ipv6": true, "nameserver": nameservers, "default-nameserver": nameservers,
	}
	servers := []string{server}
	remotes, _ := proxy["remotes"].([]map[string]any)
	for _, remote := range remotes {
		servers = append(servers, remote["server"].(string))
	}
	for _, server := range servers {
		if _, err := netip.ParseAddr(server); err != nil {
			dns["proxy-server-nameserver"] = []string{"system://"}
		}
	}
	rules = append(rules, "MATCH,"+wireGuardGroup)
	groups := []map[string]any{{"name": wireGuardGroup, "type": "select", "proxies": []string{name}}}

	root, err := proxyNode(proxy)
	if err != nil {
		return "", failure
	}
	var document yaml.Node
	if err := document.Encode(map[string]any{
		"mode": "rule", "dns": dns, "proxies": []*yaml.Node{root}, "proxy-groups": groups, "rules": rules,
	}); err != nil {
		return "", failure
	}
	out, err := encode(&document)
	if err != nil {
		return "", failure
	}
	return out, nil
}

func readWireGuard(content string) (iface, peer map[string]string, err error) {
	var section map[string]string
	var fields map[string]bool
	content = strings.TrimPrefix(content, "\ufeff")
	for index, line := range strings.Split(content, "\n") {
		lineNumber := index + 1
		line, _, _ = strings.Cut(line, "#")
		line = strings.TrimSpace(line)
		switch strings.ToLower(line) {
		case "":
			continue
		case "[interface]":
			if iface != nil || peer != nil {
				return nil, nil, fmt.Errorf("line %d: expected one [Interface] before [Peer]", lineNumber)
			}
			iface = make(map[string]string)
			// ListenPort is accepted and dropped: the pinned adapter has no listen port option.
			section, fields = iface, map[string]bool{"privatekey": true, "address": true, "dns": true, "mtu": true, "listenport": true, "reserved": true}
			continue
		case "[peer]":
			if iface == nil || peer != nil {
				return nil, nil, fmt.Errorf("line %d: expected one [Peer] after [Interface]", lineNumber)
			}
			peer = make(map[string]string)
			section, fields = peer, map[string]bool{
				"publickey": true, "presharedkey": true, "allowedips": true, "endpoint": true, "persistentkeepalive": true,
				"reserved": true,
			}
			continue
		}
		if section == nil || strings.HasPrefix(line, "[") {
			return nil, nil, fmt.Errorf("line %d: expected [Interface] or [Peer]", lineNumber)
		}
		key, value, found := strings.Cut(line, "=")
		key, value = strings.ToLower(strings.TrimSpace(key)), strings.TrimSpace(value)
		var amneziaKind amneziaFieldKind
		if peer == nil {
			amneziaKind = amneziaWGFieldKind(key)
		}
		optionalPacket := amneziaKind == amneziaSignature || amneziaKind == amneziaLegacySignature
		if !found || key == "" || (value == "" && !optionalPacket) {
			return nil, nil, fmt.Errorf("line %d: expected a setting in the form Name = Value", lineNumber)
		}
		if !fields[key] && amneziaKind == 0 {
			return nil, nil, fmt.Errorf("line %d: unsupported WireGuard or AmneziaWG setting; use a single-peer client file without extra options", lineNumber)
		}
		if previous, present := section[key]; present {
			// wg-quick(8) and wg(8) let these lists repeat; wgcf writes one line per address family.
			if key != "address" && key != "dns" && key != "allowedips" {
				return nil, nil, fmt.Errorf("line %d: duplicate WireGuard setting; keep one value or comma-separated list", lineNumber)
			}
			value = previous + ", " + value
		}
		section[key] = value
	}
	if iface == nil || peer == nil {
		return nil, nil, errors.New("expected a WireGuard file with one [Interface] and one [Peer]")
	}
	return iface, peer, nil
}

func wireGuardKey(value string, allowZero bool) bool {
	if len(value) != base64.StdEncoding.EncodedLen(32) {
		return false
	}
	decoded, err := base64.StdEncoding.Strict().DecodeString(value)
	return err == nil && len(decoded) == 32 && (allowZero || [32]byte(decoded) != [32]byte{})
}

// wireGuardReserved reads the WARP client id that WARP clients put in either section: three
// decimal bytes, optionally in brackets, or the account's base64 client_id.
func wireGuardReserved(inInterface, inPeer string) ([]int, error) {
	value := inInterface
	if inPeer != "" {
		if value != "" {
			return nil, errors.New("Reserved must appear once, in [Interface] or [Peer]")
		}
		value = inPeer
	}
	if value == "" {
		return nil, nil
	}
	invalid := errors.New("Reserved must be three bytes from 0 to 255 (1, 2, 3) or a 4-character base64 client_id")
	if !strings.Contains(value, ",") {
		decoded, err := base64.StdEncoding.Strict().DecodeString(value)
		if err != nil || len(decoded) != 3 {
			return nil, invalid
		}
		return []int{int(decoded[0]), int(decoded[1]), int(decoded[2])}, nil
	}
	if inner, bracketed := strings.CutPrefix(value, "["); bracketed {
		if value, bracketed = strings.CutSuffix(inner, "]"); !bracketed {
			return nil, invalid
		}
	}
	items := strings.Split(value, ",")
	if len(items) != 3 {
		return nil, invalid
	}
	reserved := make([]int, 3)
	for i, item := range items {
		number, err := strconv.ParseUint(strings.TrimSpace(item), 10, 8)
		if err != nil {
			return nil, invalid
		}
		reserved[i] = int(number)
	}
	return reserved, nil
}

func wireGuardAddresses(value string) (map[string]string, error) {
	addresses := make(map[string]string, 2)
	for _, item := range strings.Split(value, ",") {
		item = strings.TrimSpace(item)
		prefix, err := netip.ParsePrefix(item)
		addr := prefix.Addr()
		if err != nil {
			addr, _ = netip.ParseAddr(item) // A bare address keeps the native host-prefix default.
		}
		if !addr.IsGlobalUnicast() || addr.Is4In6() || addr.Zone() != "" {
			return nil, errors.New("[Interface] Address must contain a usable IPv4 or IPv6 address, optionally with a prefix")
		}
		field := "ip"
		if addr.Is6() {
			field = "ipv6"
		}
		if addresses[field] != "" {
			return nil, errors.New("[Interface] Address supports one IPv4 and one IPv6 address")
		}
		addresses[field] = item
	}
	return addresses, nil
}

func wireGuardAllowedIPs(value string, has4, has6 bool) ([]string, error) {
	var allowed []string
	var default4, default6 bool
	for _, item := range strings.Split(value, ",") {
		item = strings.TrimSpace(item)
		prefix, err := netip.ParsePrefix(item)
		if err != nil || prefix.Bits() != 0 || prefix.Addr() != prefix.Masked().Addr() {
			return nil, errors.New("[Peer] AllowedIPs must use default routes (0.0.0.0/0 or ::/0); selective routes are unsupported")
		}
		if prefix.Addr().Is4() {
			default4 = true
		} else {
			default6 = true
		}
		allowed = append(allowed, item)
	}
	if has4 && !default4 || has6 && !default6 {
		return nil, errors.New("[Peer] AllowedIPs needs a default route for each address family in [Interface] Address")
	}
	return allowed, nil
}

func wireGuardEndpoint(value string) (string, int, error) {
	invalid := errors.New("[Peer] Endpoint must be a hostname or IP with a port from 1 to 65535; put IPv6 in brackets")
	host, port, err := net.SplitHostPort(value)
	if err != nil {
		return "", 0, invalid
	}
	number, err := strconv.ParseUint(port, 10, 16)
	if err != nil || number == 0 {
		return "", 0, invalid
	}
	bracketed := strings.HasPrefix(value, "[")
	if addr, err := netip.ParseAddr(host); err == nil {
		if addr.IsUnspecified() || addr.IsMulticast() || addr.Zone() != "" || addr.Is6() != bracketed {
			return "", 0, invalid
		}
	} else if bracketed || !metadata.IsDomainName(host) || host == "." {
		return "", 0, invalid
	}
	return host, int(number), nil
}

func wireGuardDNS(value string, has4, has6 bool, proxyName string) ([]string, error) {
	var servers []netip.Addr
	var otherFamily bool
	for _, item := range strings.Split(value, ",") {
		item = strings.TrimSpace(item)
		addr, err := netip.ParseAddr(item)
		switch {
		case value == "": // DNS omitted.
		case err != nil && item != "." && metadata.IsDomainName(item):
			// wg-quick(8) takes a name as a search domain; the profile's resolver has no search list.
		case err != nil || !addr.IsGlobalUnicast() || addr.Is4In6() || addr.Zone() != "":
			return nil, errors.New("[Interface] DNS supports unicast IP addresses and search domains only")
		case addr.Is4() && !has4 || addr.Is6() && !has6:
			otherFamily = true // Unreachable through the tunnel; skipped while another server remains.
		default:
			servers = append(servers, addr)
		}
	}
	if len(servers) == 0 {
		if otherFamily {
			return nil, errors.New("[Interface] DNS needs a tunnel Address of the same IP family")
		}
		if has4 {
			servers = append(servers, netip.MustParseAddr("1.0.0.1"))
		}
		if has6 {
			servers = append(servers, netip.MustParseAddr("2606:4700:4700::1001"))
		}
	}
	nameservers := make([]string, 0, len(servers))
	for _, addr := range servers {
		nameservers = append(nameservers, "udp://"+net.JoinHostPort(addr.String(), "53")+"#"+proxyName)
	}
	return nameservers, nil
}
