package config

import (
	"bytes"
	"encoding/binary"
	"errors"
	"fmt"
	"math"
	"net/netip"
	"os"
	P "path"
	"runtime"
	"strings"
	"sync"
	"sync/atomic"

	"cfa/native/app"
	"cfa/native/redact"
	"cfa/native/tunnel"

	"github.com/metacubex/bbolt"
	"github.com/metacubex/mihomo/common/yaml"
	"github.com/metacubex/mihomo/component/fakeip"
	"github.com/metacubex/mihomo/component/profile/cachefile"
	"github.com/metacubex/mihomo/component/resolver"
	"github.com/metacubex/mihomo/config"
	C "github.com/metacubex/mihomo/constant"
	"github.com/metacubex/mihomo/hub"
	"github.com/metacubex/mihomo/log"
	"go4.org/netipx"
)

func logDns(cfg *config.RawConfig) {
	bytes, err := yaml.Marshal(&cfg.DNS)
	if err != nil {
		log.Warnln("Marshal dns: %s", err.Error())

		return
	}

	log.Infoln("dns:")

	// The live log and the recorder take it whole: a DoH resolver's path or user is often an account's id (F-736).
	for _, line := range strings.Split(string(bytes), "\n") {
		log.Infoln("  %s", redact.Links(line))
	}
}

func UnmarshalAndPatch(profilePath string) (*config.RawConfig, error) {
	return unmarshalAndPatch(profilePath, ReadOverride(OverrideSlotSession), currentUserRules())
}

func unmarshalAndPatch(profilePath, session string, rules []UserRule) (*config.RawConfig, error) {
	configPath := P.Join(profilePath, "config.yaml")

	configData, err := os.ReadFile(configPath)
	if err != nil {
		return nil, err
	}

	rawConfig, err := config.UnmarshalRawConfig(configData)
	if err != nil {
		return nil, err
	}

	if err := process(rawConfig, profilePath, session, rules); err != nil {
		return nil, err
	}

	return rawConfig, nil
}

func Parse(rawConfig *config.RawConfig) (*config.Config, error) {
	cfg, err := config.ParseRawConfig(rawConfig)
	if err != nil {
		return nil, err
	}

	return cfg, nil
}

// ValidateConfig разбирает конфиг из каталога так же, как загрузка, но ничего не применяет
// и не качает (D-124): ошибка YAML приходит с номером строки, ошибка содержимого — с именем
// узла или группы. Провайдеры не скачиваются — их проверит загрузка.
func ValidateConfig(path string) error {
	rawCfg, err := UnmarshalAndPatch(path)
	if err != nil {
		return err
	}

	_, err = validate(rawCfg)

	return err
}

// validate parses a config that will not be applied. Its fake-ip pool is made in memory: a
// pool on the core's cache file works on the table of the running core, and making one
// deleted that table (F-285).
func validate(rawConfig *config.RawConfig) (*config.Config, error) {
	rawConfig.Profile.StoreFakeIP = false

	parseLock.Lock()
	defer parseLock.Unlock()

	return Parse(rawConfig)
}

// keptFakeIPNames bounds a fake-ip table kept across starts of the tunnel: a start that finds
// more names than this empties the table (D-303). Half of the template's /16, so a kept table
// does not wrap before it unless a single run asks more new names than that.
var keptFakeIPNames uint64 = 32768

// What the wrapper relies on inside the core's cache file and fake-ip pool
// (clash/component/profile/cachefile/cache.go, clash/component/fakeip/pool.go). Pinned by
// TestFakeIPCoreLayout.
const (
	fakeIPBucket   = "fakeip"
	fakeIPBucket6  = "fakeip6"
	fakeIPPlaceKey = "key-offset-fake-ip"
	fakeIPWrapKey  = "key-cycle-fake-ip"
)

// keepFakeIP prepares the fake-ip table in the cache file for the pool the coming parse makes
// (F-285). The core writes where allocation stands only in executor.Shutdown, which is never
// called here; a pool that finds no such record deletes the table, and one that finds an old
// record hands out addresses that are taken.
//
// A reload: the place of the running pool is written, the new pool goes on from it, and the
// addresses apps hold keep their names. A start with no core running: the table of the previous
// run is kept where that is sound — resumeFakeIP. A name asked between this call and the takeover
// keeps its place too: the takeover copies it from the old pool (mihomo#3283).
func keepFakeIP(rawCfg *config.RawConfig) {
	if resolver.DefaultHostMapper.Load() != nil {
		resolver.StoreFakePoolState()

		return
	}

	cache := cachefile.Cache()
	if cache.DB == nil {
		return
	}

	// The conditions the core makes each pool under (clash/config/config.go, parseIPV6 and
	// parseDNS). It also drops the IPv6 pool when the system has no IPv6; a table kept for that
	// case waits unused.
	fakeIP := rawCfg.DNS.EnhancedMode == C.DNSFakeIP
	resumeFakeIP(cache.FakeIpStore(), fakeIPBucket, fakeIP, rawCfg.DNS.FakeIPRange)
	resumeFakeIP(cache.FakeIpStore6(), fakeIPBucket6, fakeIP && rawCfg.IPv6, rawCfg.DNS.FakeIPRange6)
}

// resumeFakeIP lets the coming pool go on with the table of the previous run (D-303). A stop
// writes nothing, so the place stored in the table dates from the last reload; but a pool deletes
// only at the address it is about to give, so a table that never wrapped is filled from its first
// address up, and its highest taken address is where allocation stood. Where that cannot be
// relied on, the table is emptied, as every start did before.
func resumeFakeIP(store *cachefile.FakeIpStore, bucket string, enabled bool, ipRange string) {
	prefix, err := netip.ParsePrefix(ipRange)
	if !enabled || err != nil {
		_ = store.FlushFakeIP()

		return
	}

	// The pool's own bounds (fakeip.New): it starts at the network + 4 and never gives the last.
	first := prefix.Masked().Addr().Next().Next().Next().Next()
	last := netipx.PrefixLastIP(prefix)
	if !first.IsValid() || !first.Less(last) {
		_ = store.FlushFakeIP()

		return
	}

	_, wrapped := store.GetByHost(fakeIPWrapKey)
	top := fakeIPTop(store.DB, bucket, first, last)
	names := fakeIPCount(first, top)

	why := ""
	switch {
	case wrapped:
		why = ": it wrapped"
	case !top.IsValid():
	case top.Next() == last:
		why = ": it is full"
	case names > keptFakeIPNames:
		why = fmt.Sprintf(": %d names, more than %d", names, keptFakeIPNames)
	default:
		if place, found := store.GetByHost(fakeIPPlaceKey); !found || place != top {
			store.PutByHost(fakeIPPlaceKey, top)
		}
		log.Infoln("[FakeIP] %s: names kept: %d", prefix, names)

		return
	}

	_ = store.FlushFakeIP()
	log.Infoln("[FakeIP] %s: a clean table%s", prefix, why)
}

// fakeIPTop is the highest address of [first, last) taken in the table. The keys of a bucket are
// sorted bytes, and an address is a key of its own length next to the names.
func fakeIPTop(db *bbolt.DB, bucket string, first, last netip.Addr) (top netip.Addr) {
	firstKey, lastKey := first.AsSlice(), last.AsSlice()

	_ = db.View(func(tx *bbolt.Tx) error {
		b := tx.Bucket([]byte(bucket))
		if b == nil {
			return nil
		}

		c := b.Cursor()
		k, _ := c.Seek(lastKey)
		if k == nil {
			k, _ = c.Last()
		} else {
			k, _ = c.Prev()
		}
		for ; k != nil && bytes.Compare(k, firstKey) >= 0; k, _ = c.Prev() {
			if len(k) == len(firstKey) {
				top, _ = netip.AddrFromSlice(k)

				return nil
			}
		}

		return nil
	})

	return
}

// fakeIPCount is the number of addresses from first to top, both included; none for no top.
// Only its comparison with the bound matters, so a count past 64 bits reads as the most there is.
func fakeIPCount(first, top netip.Addr) uint64 {
	if !top.IsValid() {
		return 0
	}

	a, b := first.As16(), top.As16()
	if !bytes.Equal(a[:8], b[:8]) {
		return math.MaxUint64
	}

	return binary.BigEndian.Uint64(b[8:]) - binary.BigEndian.Uint64(a[8:]) + 1
}

// A reset voids a load in flight (D-460). The stop resets the core without waiting for a load, and
// parsing holds no lock: a config parsed across the reset would land over the default one and keep
// its ports and timers with the VPN off. `hub.ApplyConfig` takes the executor's mux only for
// itself, so the check before it needs a lock of its own.
var (
	applyLock sync.Mutex
	resets    atomic.Uint64
)

// Parses do not overlap (D-500, F-486). The core's parse sets the live geodata settings, UA and ETag
// support to the parsed config's and at its end restores what it found at its start
// (`temporaryUpdateGeneral`, clash/config/config.go; the fork keeps mode, IPv6 and the dialer out of
// it, D-674): a parse that spans the apply of a load would restore the previous config's settings
// over the loaded ones. So a load holds this across its apply too. A reset stays outside, so that a stop does not wait for a load or a validation (D-460); one
// that overlaps a parse may leave the stopped core with stale general settings, which the next load
// replaces.
var parseLock sync.Mutex

var errReset = errors.New("a reset came during the load, the config is not applied")

// applyConfig applies cfg and closes the replaced config's WireGuard, AmneziaWG and OpenVPN nodes (F-818,
// D-671). The core leaves a replaced node to garbage collection, a minute or more, and a WireGuard node keeps
// its session and keepalive until then with its successor's private key: the peer serves one of the two, and
// their packets keep taking the session from each other. An OpenVPN server likewise drops one of two sessions
// with one certificate. The replaced node's connections cannot outlive that anyway.
func applyConfig(cfg *config.Config) {
	replaced := tunnel.SessionNodes()
	hub.ApplyConfig(cfg)
	current := tunnel.SessionNodes()
	for _, node := range replaced {
		kept := false
		for _, c := range current {
			kept = kept || c == node
		}
		if !kept {
			_ = node.Close()
		}
	}
}

func applyUnlessReset(generation uint64, apply func() error) error {
	applyLock.Lock()
	defer applyLock.Unlock()

	if resets.Load() != generation {
		return errReset
	}

	return apply()
}

func Load(path string) error {
	generation := resets.Load()

	rawCfg, err := UnmarshalAndPatch(path)
	if err != nil {
		log.Errorln("Load %s: %s", path, err.Error())

		return err
	}

	logDns(rawCfg)

	keepFakeIP(rawCfg)

	parseLock.Lock()
	defer parseLock.Unlock()

	cfg, err := Parse(rawCfg)
	if err != nil {
		log.Errorln("Load %s: %s", path, err.Error())

		return err
	}

	if err := applyUnlessReset(generation, func() error {
		applyConfig(cfg)
		return nil
	}); err != nil {
		log.Warnln("Load %s: %s", path, errReset.Error())

		return err
	}

	app.ApplySubtitlePattern(rawCfg.ClashForAndroid.UiSubtitlePattern)

	runtime.GC()

	return nil
}

// PreparedLoad holds the parsed candidate while Android decides whether it can replace the TUN.
// The candidate's fake-IP pools use memory until it is committed.
type PreparedLoad struct {
	generation uint64
	raw        *config.RawConfig
	config     *config.Config
}

func PrepareLoad(path, session, rules string) (*PreparedLoad, error) {
	generation := resets.Load()
	decodedRules, err := decodeUserRules(rules)
	if err != nil {
		return nil, err
	}
	raw, err := unmarshalAndPatch(path, session, decodedRules)
	if err != nil {
		return nil, err
	}
	persist := raw.Profile.StoreFakeIP
	cfg, err := validate(raw)
	if err != nil {
		return nil, err
	}
	raw.Profile.StoreFakeIP = persist
	return &PreparedLoad{generation: generation, raw: raw, config: cfg}, nil
}

func (p *PreparedLoad) Apply() error {
	parseLock.Lock()
	defer parseLock.Unlock()

	return applyUnlessReset(p.generation, func() error {
		logDns(p.raw)
		keepFakeIP(p.raw)
		if p.raw.Profile.StoreFakeIP {
			// The prefixes have already passed fakeip.New during parsing.
			for _, pool := range []**fakeip.Pool{&p.config.DNS.FakeIPPool, &p.config.DNS.FakeIPPool6} {
				if *pool != nil {
					persistent, err := fakeip.New(fakeip.Options{IPNet: (*pool).IPNet(), Persistence: true})
					if err != nil {
						return err
					}
					*pool = persistent
				}
			}
			p.config.Profile.StoreFakeIP = true
		}
		applyConfig(p.config)
		app.ApplySubtitlePattern(p.raw.ClashForAndroid.UiSubtitlePattern)
		return nil
	})
}

func LoadDefault() {
	cfg, err := config.Parse([]byte{})
	if err != nil {
		panic(err.Error())
	}

	applyLock.Lock()
	defer applyLock.Unlock()

	resets.Add(1)
	applyConfig(cfg)
}
