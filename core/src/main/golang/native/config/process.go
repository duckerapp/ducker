package config

import (
	"encoding/json"
	"errors"
	"fmt"
	"strings"

	"github.com/dlclark/regexp2"

	"cfa/native/common"

	"github.com/metacubex/mihomo/common/utils"
	"github.com/metacubex/mihomo/config"
	C "github.com/metacubex/mihomo/constant"
	"github.com/metacubex/mihomo/log"
)

var processors = []processor{
	patchGeneral,
	patchProfile,
	patchDns,
	patchTun,
	patchListeners,
	patchProviders,
	patchEmptyFallback,
}

type processor func(cfg *config.RawConfig, profileDir string) error

func patchOverride(cfg *config.RawConfig, session string) {
	if err := json.NewDecoder(strings.NewReader(ReadOverride(OverrideSlotPersist))).Decode(cfg); err != nil {
		log.Warnln("Apply persist override: %s", err.Error())
	}
	if err := json.NewDecoder(strings.NewReader(session)).Decode(cfg); err != nil {
		log.Warnln("Apply session override: %s", err.Error())
	}
}

func patchGeneral(cfg *config.RawConfig, _ string) error {
	cfg.Interface = ""
	cfg.RoutingMark = 0
	if cfg.ExternalController != "" || cfg.ExternalControllerTLS != "" {
		// ducker: панель лежит в своём каталоге рядом с домом ядра, а не в каталоге
		// профиля (D-33). Так она не зависит от профиля и переживает его обновление,
		// при котором каталог профиля пересоздаётся целиком.
		cfg.ExternalUI = "dashboard"
	}

	return nil
}

func patchProfile(cfg *config.RawConfig, _ string) error {
	cfg.Profile.StoreSelected = false
	cfg.Profile.StoreFakeIP = true

	return nil
}

func patchDns(cfg *config.RawConfig, profileDir string) error {
	// Провайдер мог отключить DNS ядра сознательно — тогда не трогаем раздел вообще
	// (инвариант 1). Отличить это от отсутствия раздела по RawConfig нельзя, см.
	// dnsExplicitlyDisabled.
	if dnsExplicitlyDisabled(rawDocument(profileDir)) {
		return nil
	}

	if !cfg.DNS.Enable {
		cfg.DNS = config.DefaultRawConfig().DNS
		cfg.DNS.Enable = true
		cfg.DNS.NameServer = defaultNameServers
		cfg.DNS.EnhancedMode = C.DNSFakeIP
		cfg.DNS.FakeIPRange = defaultFakeIPRange
		cfg.DNS.FakeIPFilter = defaultFakeIPFilter

		cfg.ClashForAndroid.AppendSystemDNS = true
	}

	if cfg.ClashForAndroid.AppendSystemDNS {
		cfg.DNS.NameServer = append(cfg.DNS.NameServer, "system://")
	}

	return nil
}

func patchTun(cfg *config.RawConfig, _ string) error {
	cfg.Tun.Enable = false
	cfg.Tun.AutoRoute = false
	cfg.Tun.AutoDetectInterface = false
	return nil
}

func patchListeners(cfg *config.RawConfig, _ string) error {
	newListeners := make([]map[string]any, 0, len(cfg.Listeners))
	for _, mapping := range cfg.Listeners {
		if proxyType, existType := mapping["type"].(string); existType {
			switch proxyType {
			case "tproxy", "redir", "tun":
				continue // remove those listeners which is not supported
			}
		}
		newListeners = append(newListeners, mapping)
	}
	cfg.Listeners = newListeners
	return nil
}

func patchProviders(cfg *config.RawConfig, profileDir string) error {
	forEachProviders(cfg, func(index int, total int, key string, provider map[string]any, prefix string) {
		path, _ := provider["path"].(string)
		if len(path) > 0 {
			path = common.ResolveAsRoot(path)
		} else if url, ok := provider["url"].(string); ok {
			path = prefix + "/" + utils.MakeHash([]byte(url)).String() // same as C.GetPathByHash
		} else {
			return // both path and url are empty, maybe inline provider
		}
		provider["path"] = profileDir + "/providers/" + path
	})

	return nil
}

// patchEmptyFallback makes a group left with no nodes block its traffic (D-679). The core's default for such a
// group is `COMPATIBLE`, a direct exit: a proxy-provider that is unreachable, empty or broken, or a filter that
// matches nothing, would send the group's traffic past the VPN. A group's own `empty-fallback` is kept.
func patchEmptyFallback(cfg *config.RawConfig, _ string) error {
	for _, group := range cfg.ProxyGroup {
		if fallback, _ := group["empty-fallback"].(string); fallback == "" {
			group["empty-fallback"] = "REJECT"
		}
	}

	return nil
}

func validConfig(cfg *config.RawConfig, _ string) error {
	if len(cfg.Proxy) == 0 && len(cfg.ProxyProvider) == 0 {
		return errors.New("profile does not contain `proxies` or `proxy-providers`")
	}

	if _, err := regexp2.Compile(cfg.ClashForAndroid.UiSubtitlePattern, 0); err != nil {
		return fmt.Errorf("compile ui-subtitle-pattern: %s", err.Error())
	}

	return nil
}

func process(cfg *config.RawConfig, profileDir, session string, rules []UserRule) error {
	// Only the overrides can set the external controller.
	cfg.ExternalController = ""
	cfg.ExternalControllerTLS = ""
	patchOverride(cfg, session)
	for _, p := range processors {
		if err := p(cfg, profileDir); err != nil {
			return err
		}
	}

	if err := applyUserRules(cfg, rules); err != nil {
		return err
	}
	return validConfig(cfg, profileDir)
}
