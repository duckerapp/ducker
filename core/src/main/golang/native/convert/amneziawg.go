package convert

import (
	"bufio"
	"encoding/hex"
	"errors"
	"fmt"
	"math"
	"strconv"
	"strings"
	"time"
)

const maxAmneziaDatagram = 65507 // UDP payload limit for IPv4.

type amneziaFieldKind byte

const (
	amneziaNumber amneziaFieldKind = iota + 1
	amneziaHeader
	amneziaSignature
	amneziaLegacySignature
	amneziaLegacyInterval
	amneziaV3Key
	amneziaV3Range
	amneziaV3Flag
)

var amneziaFields = []struct {
	name, yamlKey string
	kind          amneziaFieldKind
}{
	{"Jc", "jc", amneziaNumber},
	{"Jmin", "jmin", amneziaNumber},
	{"Jmax", "jmax", amneziaNumber},
	{"S1", "s1", amneziaNumber},
	{"S2", "s2", amneziaNumber},
	{"S3", "s3", amneziaNumber},
	{"S4", "s4", amneziaNumber},
	{"H1", "h1", amneziaHeader},
	{"H2", "h2", amneziaHeader},
	{"H3", "h3", amneziaHeader},
	{"H4", "h4", amneziaHeader},
	{"I1", "i1", amneziaSignature},
	{"I2", "i2", amneziaSignature},
	{"I3", "i3", amneziaSignature},
	{"I4", "i4", amneziaSignature},
	{"I5", "i5", amneziaSignature},
	{"J1", "j1", amneziaLegacySignature},
	{"J2", "j2", amneziaLegacySignature},
	{"J3", "j3", amneziaLegacySignature},
	{"Itime", "itime", amneziaLegacyInterval},
	{"HeaderProtectionKey", "header-protection-key", amneziaV3Key},
	{"ContentPaddingAddition", "content-padding-addition", amneziaV3Range},
	{"RekeyAfterTime", "rekey-after-time", amneziaV3Range},
	{"RekeyTimeout", "rekey-timeout", amneziaV3Range},
	{"RejectAfterTime", "reject-after-time", amneziaV3Range},
	{"KeepaliveTimeout", "keepalive-timeout", amneziaV3Range},
	{"MaxHandshakeAttempts", "max-handshake-attempts", amneziaV3Range},
	{"RandomTrailers", "random-trailers", amneziaV3Flag},
	{"DisableCookies", "disable-cookies", amneziaV3Flag},
}

func amneziaWGFieldKind(key string) amneziaFieldKind {
	for _, field := range amneziaFields {
		if strings.EqualFold(key, field.name) {
			return field.kind
		}
	}
	return 0
}

func amneziaWGOptions(iface map[string]string, mtu int) (map[string]any, error) {
	options := make(map[string]any)
	version := 1
	var seen, enabled, legacyOnly, v3 bool
	headers := [4]amneziaRange{{1, 1}, {2, 2}, {3, 3}, {4, 4}}
	for _, field := range amneziaFields {
		value, present := iface[strings.ToLower(field.name)]
		if !present {
			continue
		}
		seen = true
		switch field.kind {
		case amneziaNumber:
			limit := uint64(maxAmneziaDatagram)
			if field.yamlKey == "jc" {
				limit = 128 // The native AmneziaWG configuration limit.
			}
			number, err := strconv.ParseUint(value, 10, 16)
			if err != nil || number > limit {
				return nil, fmt.Errorf("[Interface] %s must be between 0 and %d", field.name, limit)
			}
			options[field.yamlKey] = int(number)
			enabled = enabled || number != 0
		case amneziaHeader, amneziaV3Range:
			bounds, ok := parseAmneziaRange(value)
			if !ok || field.yamlKey == "content-padding-addition" && bounds.high > maxAmneziaDatagram {
				return nil, fmt.Errorf("[Interface] %s must be an unsigned number or an ordered min-max range within the supported size", field.name)
			}
			if field.kind == amneziaHeader {
				headers[field.yamlKey[1]-'1'] = bounds
				enabled = true
				if strings.Contains(value, "-") {
					version = 2
				}
			} else {
				v3 = true
			}
			options[field.yamlKey] = value
		case amneziaSignature, amneziaLegacySignature:
			if value != "" {
				options[field.yamlKey] = value
				enabled = true
				legacyOnly = legacyOnly || field.kind == amneziaLegacySignature
			}
		case amneziaLegacyInterval:
			seconds, err := strconv.ParseUint(value, 10, 63)
			if err != nil || seconds > uint64(math.MaxInt64/int64(time.Second)) {
				return nil, errors.New("[Interface] Itime must be a nonnegative interval in seconds")
			}
			options[field.yamlKey] = int64(seconds)
			enabled = enabled || seconds != 0
			legacyOnly = legacyOnly || seconds != 0
		case amneziaV3Key:
			if !wireGuardKey(value, false) {
				return nil, errors.New("[Interface] HeaderProtectionKey must be a nonzero 32-byte key in base64")
			}
			options[field.yamlKey] = value
			v3 = true
		case amneziaV3Flag:
			enabled, err := strconv.ParseBool(value)
			if err != nil {
				return nil, fmt.Errorf("[Interface] %s must be true or false", field.name)
			}
			options[field.yamlKey] = enabled
			v3 = true
		}
	}
	if !seen {
		return nil, nil
	}
	if !enabled && !v3 {
		return nil, errors.New("[Interface] AmneziaWG settings are empty or disabled; use the complete client file")
	}
	if legacyOnly && (version == 2 || v3) {
		return nil, errors.New("[Interface] J1–J3 and Itime are AmneziaWG 1.5 settings and conflict with ranged headers or version 3 settings")
	}
	if v3 {
		version = 3
	}
	if err := validateAmneziaPackets(options, headers, version, mtu); err != nil {
		return nil, err
	}
	options["version"] = version
	return options, nil
}

type amneziaRange struct{ low, high uint64 }

func parseAmneziaRange(value string) (amneziaRange, bool) {
	first, last, ranged := strings.Cut(value, "-")
	low, err := strconv.ParseUint(first, 10, 32)
	if err != nil {
		return amneziaRange{}, false
	}
	if !ranged {
		return amneziaRange{low, low}, true
	}
	high, err := strconv.ParseUint(last, 10, 32)
	return amneziaRange{low, high}, err == nil && low <= high && high-low < math.MaxUint32
}

func validateAmneziaPackets(options map[string]any, headers [4]amneziaRange, version, mtu int) error {
	jc, _ := options["jc"].(int)
	jmin, _ := options["jmin"].(int)
	jmax, _ := options["jmax"].(int)
	if jmin > jmax || jc > 0 && jmax == 0 {
		return errors.New("[Interface] Jmin must be at most Jmax, and Jmax must be positive when Jc is enabled")
	}
	if mtu == 0 {
		mtu = 1408 // Default MTU of the pinned mihomo WireGuard adapter.
	}
	sizes := [4]int{148, 92, 64, 32}
	_, protected := options["header-protection-key"]
	for i, key := range []string{"s1", "s2", "s3", "s4"} {
		padding, _ := options[key].(int)
		if protected && padding < 12 {
			// Header protection takes its 12-byte nonce from each padding (device/uapi.go:852–858 of the v3 engine).
			return errors.New("[Interface] HeaderProtectionKey requires S1–S4 to be at least 12")
		}
		sizes[i] += padding
		if sizes[i] > maxAmneziaDatagram || i == 3 && sizes[i]+mtu > maxAmneziaDatagram {
			return errors.New("[Interface] S1–S4 and MTU must fit in a UDP packet")
		}
		header := &headers[i]
		if version != 3 && header.low <= 4 {
			defaultHeader := uint64(i + 1)
			source, _ := options[fmt.Sprintf("h%d", i+1)].(string)
			zeroDefault := *header == (amneziaRange{0, 0}) && !strings.Contains(source, "-")
			if !zeroDefault && *header != (amneziaRange{defaultHeader, defaultHeader}) {
				return fmt.Errorf("[Interface] H%d would be replaced by the legacy engine; use its default or values greater than 4", i+1)
			}
			*header = amneziaRange{defaultHeader, defaultHeader}
		}
		for j := 0; j < i; j++ {
			if header.low <= headers[j].high && headers[j].low <= header.high {
				return errors.New("[Interface] H1–H4 must not overlap")
			}
			if version != 3 && sizes[i] == sizes[j] {
				return errors.New("[Interface] S1–S4 must produce distinct packet sizes in the legacy AmneziaWG engine")
			}
		}
	}
	for _, group := range []string{"i12345", "j123"} {
		var gap bool
		for _, index := range group[1:] {
			key := group[:1] + string(index)
			value, _ := options[key].(string)
			if value == "" {
				gap = true
				continue
			}
			if version != 3 && gap {
				name := strings.ToUpper(group[:1])
				return fmt.Errorf("[Interface] %s packets must be numbered consecutively from %s1 in the legacy AmneziaWG engine", name, name)
			}
			if !validAmneziaSignature(value, version) {
				return fmt.Errorf("[Interface] %s must be a valid AmneziaWG packet tag sequence for this engine", strings.ToUpper(key))
			}
		}
	}
	return nil
}

// Both engines ignore some stray text in tag sequences. The legacy one also assumes
// a tag name matched before indexing it. Check the complete value before passing it on.
func validAmneziaSignature(value string, version int) bool {
	if len(value) >= bufio.MaxScanTokenSize-4 { // IPC adds the key, equals sign and newline.
		return false
	}
	var size uint64
	var timestamp, counter bool
	for value != "" {
		tag, rest, closed := strings.Cut(value, ">")
		if !closed || !strings.HasPrefix(tag, "<") || strings.ContainsAny(tag, "\r\x00") {
			return false
		}
		fields := strings.FieldsFunc(tag[1:], func(r rune) bool { return r == ' ' || r == '\t' })
		if len(fields) == 0 || len(fields) > 2 || !strings.HasPrefix(tag[1:], fields[0]) {
			return false
		}
		if len(fields) == 1 && tag[1:] != fields[0] {
			return false
		}
		switch fields[0] {
		case "b":
			if len(fields) != 2 {
				return false
			}
			digits, found := strings.CutPrefix(fields[1], "0x")
			if !found && version != 3 {
				digits, found = strings.CutPrefix(fields[1], "0X")
			}
			if !found || digits == "" {
				return false
			}
			if version != 3 && len(digits)%2 != 0 {
				digits = "0" + digits
			}
			data, err := hex.DecodeString(digits)
			if err != nil || len(data) == 0 {
				return false
			}
			size += uint64(len(data))
		case "r", "rc", "rd", "wt", "dz":
			if len(fields) != 2 || fields[0] == "wt" && version == 3 || fields[0] == "dz" && version != 3 {
				return false
			}
			length, err := strconv.ParseUint(fields[1], 10, 16)
			if err != nil || fields[0] == "wt" && length > 5000 || version != 3 && fields[0] != "wt" && length > 1000 {
				return false
			}
			if fields[0] != "wt" {
				size += length
			}
		case "t":
			if len(fields) != 1 || version != 3 && timestamp {
				return false
			}
			timestamp = true
			size += 4
		case "c":
			if len(fields) != 1 || version == 3 || counter {
				return false
			}
			counter = true
			size += 8
		case "d", "ds":
			if len(fields) != 1 || version != 3 {
				return false
			}
		default:
			return false
		}
		if size > maxAmneziaDatagram {
			return false
		}
		value = strings.TrimLeft(rest, " \t")
	}
	return true
}
