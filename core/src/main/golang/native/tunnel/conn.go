package tunnel

import (
	"github.com/metacubex/mihomo/adapter/outboundgroup"
	C "github.com/metacubex/mihomo/constant"
	"github.com/metacubex/mihomo/tunnel"
	"github.com/metacubex/mihomo/tunnel/statistic"
)

func CloseAllConnections() {
	statistic.DefaultManager.Range(func(c statistic.Tracker) bool {
		_ = c.Close()
		return true
	})
}

func CloseTunConnections() {
	statistic.DefaultManager.Range(func(c statistic.Tracker) bool {
		if c.Info().Metadata.Type == C.TUN {
			_ = c.Close()
		}
		return true
	})
}

// CloseConnections closes the ones of these ids still open: «Сбросить» on a narrowed «Подключения».
func CloseConnections(ids []string) {
	for _, id := range ids {
		if c := statistic.DefaultManager.Get(id); c != nil {
			_ = c.Close()
		}
	}
}

func closeMatch(filter func(conn C.Connection) bool) {
	statistic.DefaultManager.Range(func(c statistic.Tracker) bool {
		if filter(c) {
			_ = c.Close()
		}
		return true
	})
}

// closeConnByGroup closes the group's connections that do not go through member: the ones a
// new choice in the group leaves on another node. A stored choice applied again after a reload
// is the one they were made with, and they stay (F-285).
func closeConnByGroup(group, member string) {
	closeMatch(func(conn C.Connection) bool {
		return offMember(conn.Chains(), group, member)
	})
}

// offMember reports whether a connection goes through group by a member other than member. A
// chain names the node first and then every group the node was reached through, each right
// after the member it used (`AppendToChains`, `adapter/outbound/base.go`).
func offMember(chain []string, group, member string) bool {
	for i, name := range chain {
		if name == group {
			return i == 0 || chain[i-1] != member
		}
	}

	return false
}

// route is a group of the loaded config: its members and, for a selector, the member it uses now.
type route struct {
	members map[string]bool
	now     string // empty for a group that picks by itself: url-test, fallback, load-balance
}

// CloseStaleConnections closes what a reload of the same subscription left on a way the config no longer
// has: a group gone, a member gone from its group, or a selector now on another member (audit M4). A group
// that picks by itself keeps the connections of a member it still has: a reload alone closes nothing (D-300).
func CloseStaleConnections() {
	proxies := tunnel.Proxies()
	names := make(map[string]bool, len(proxies))
	routes := map[string]route{}

	for name, p := range proxies {
		names[name] = true

		g, ok := p.Adapter().(outboundgroup.ProxyGroup)
		if !ok {
			continue
		}

		r := route{members: map[string]bool{}}
		for _, m := range g.Proxies() {
			r.members[m.Name()] = true
		}
		if p.Type() == C.Selector {
			r.now = g.Now()
		}

		routes[name] = r
	}

	closeMatch(func(conn C.Connection) bool {
		return stale(conn.Chains(), names, routes)
	})
}

// stale reports whether a chain (the node first, then each group after the member it used) is no longer a
// way of the config: names are its top-level proxies, routes its groups. A chain of one is a rule's own
// target, DIRECT or REJECT among them: it stays while the config has that name.
func stale(chain []string, names map[string]bool, routes map[string]route) bool {
	if len(chain) == 1 {
		return !names[chain[0]]
	}

	for i := 1; i < len(chain); i++ {
		r, ok := routes[chain[i]]
		if !ok || !r.members[chain[i-1]] || r.now != "" && r.now != chain[i-1] {
			return true
		}
	}

	return false
}
