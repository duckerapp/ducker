//go:build !linux

package tunrecovery

import "net"

func inspect(net.Listener) (uint64, bool, error) {
	return 0, false, nil
}
