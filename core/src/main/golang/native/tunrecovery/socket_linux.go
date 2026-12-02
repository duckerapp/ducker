package tunrecovery

import (
	"net"
	"syscall"

	"golang.org/x/sys/unix"
)

func inspect(listener net.Listener) (cookie uint64, listening bool, err error) {
	socket, ok := listener.(syscall.Conn)
	if !ok {
		return 0, false, nil
	}
	raw, err := socket.SyscallConn()
	if err != nil {
		return 0, false, err
	}
	var optErr error
	err = raw.Control(func(fd uintptr) {
		cookie, optErr = unix.GetsockoptUint64(int(fd), unix.SOL_SOCKET, unix.SO_COOKIE)
		if optErr != nil {
			return
		}
		var state int
		state, optErr = unix.GetsockoptInt(int(fd), unix.SOL_SOCKET, unix.SO_ACCEPTCONN)
		listening = state == 1
	})
	if err != nil {
		return 0, false, err
	}
	return cookie, listening, optErr
}
