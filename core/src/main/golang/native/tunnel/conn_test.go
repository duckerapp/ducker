package tunnel

import "testing"

// Which connections a choice in a group closes: those left on another member. A choice applied
// again after a reload is the one they were made with, and nothing is closed (F-285).
func TestOffMember(t *testing.T) {
	cases := []struct {
		name          string
		chain         []string
		group, member string
		want          bool
	}{
		{"made through the chosen node", []string{"Paris", "Main"}, "Main", "Paris", false},
		{"made through another node", []string{"Oslo", "Main"}, "Main", "Paris", true},
		{"made through the chosen automatic group", []string{"Oslo", "Auto", "Main"}, "Main", "Auto", false},
		{"made through an automatic group, a node is chosen now", []string{"Oslo", "Auto", "Main"}, "Main", "Oslo", true},
		{"came to the group from an outer one", []string{"Paris", "Main", "Video"}, "Main", "Paris", false},
		{"came from an outer one through another node", []string{"Oslo", "Main", "Video"}, "Main", "Paris", true},
		{"the choice is made in the outer group", []string{"Paris", "Main", "Video"}, "Video", "Main", false},
		{"does not go through the group", []string{"DIRECT", "Bypass"}, "Main", "Paris", false},
		{"a node named like the chosen one, in another group", []string{"Paris", "Bypass"}, "Main", "Paris", false},
	}

	for _, c := range cases {
		if got := offMember(c.chain, c.group, c.member); got != c.want {
			t.Errorf("%s: chain %v, %s -> %s: %v, expected %v", c.name, c.chain, c.group, c.member, got, c.want)
		}
	}
}

// Which connections a reload of the same subscription leaves on a way its config no longer has (audit M4).
func TestStale(t *testing.T) {
	set := func(names ...string) map[string]bool {
		m := map[string]bool{}
		for _, n := range names {
			m[n] = true
		}
		return m
	}
	names := set("DIRECT", "REJECT", "Main", "Auto", "Video", "Bypass", "Solo")
	routes := map[string]route{
		"Main":   {members: set("Paris", "Oslo", "Auto"), now: "Paris"},
		"Auto":   {members: set("Oslo", "Rome")},
		"Video":  {members: set("Main", "DIRECT"), now: "Main"},
		"Bypass": {members: set("DIRECT", "Paris"), now: "DIRECT"},
	}

	cases := []struct {
		name  string
		chain []string
		want  bool
	}{
		{"a rule sends it direct", []string{"DIRECT"}, false},
		{"a rule rejects it", []string{"REJECT"}, false},
		{"direct through a group that still picks DIRECT", []string{"DIRECT", "Bypass"}, false},
		{"on the selector's member", []string{"Paris", "Main"}, false},
		{"through two groups, both as they were", []string{"Paris", "Main", "Video"}, false},
		{"an automatic group's member that is still there", []string{"Rome", "Auto"}, false},
		{"a rule's own node that is still there", []string{"Solo"}, false},
		{"no chain", nil, false},
		{"the node is gone from the selector", []string{"DE-1", "Main"}, true},
		{"the selector now uses another member", []string{"Oslo", "Main"}, true},
		{"the node is gone from an automatic group", []string{"Berlin", "Auto"}, true},
		{"the group is gone", []string{"Paris", "Old name"}, true},
		{"an outer group now uses another member", []string{"DIRECT", "Video"}, true},
		{"a rule's own node is gone", []string{"Gone"}, true},
	}

	for _, c := range cases {
		if got := stale(c.chain, names, routes); got != c.want {
			t.Errorf("%s: chain %v: %v, expected %v", c.name, c.chain, got, c.want)
		}
	}
}
