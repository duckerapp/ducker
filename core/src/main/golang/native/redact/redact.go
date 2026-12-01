// Package redact keeps the secrets of links out of log lines.
package redact

import (
	"regexp"
	"strings"
)

// A link's user, path and query: where providers, DoH resolvers and redirects carry a person's token. The user ends
// before a '?' or '#': an '@' in a query of a link with no path is not one (F-738).
var link = regexp.MustCompile(`([a-zA-Z][a-zA-Z0-9+.-]*://)(?:[^/\s"'@?#]*@)?([^/\s"'?#]+)([^\s"']*)`)

// Links leaves every link in text with only its scheme and host.
func Links(text string) string {
	if !strings.Contains(text, "://") {
		return text
	}
	return link.ReplaceAllStringFunc(text, func(l string) string {
		m := link.FindStringSubmatch(l)
		if m[3] == "" && !strings.Contains(l, "@") {
			return l
		}
		return m[1] + m[2] + "/…"
	})
}
