package tunfd

import (
	"os"
	"sync"

	"golang.org/x/sys/unix"
)

var pending sync.Map

// Register owns the descriptor detached by Android. The stack receives
// only its number in Options, so Adopt recovers this same file handle.
func Register(fd int) (int, *os.File, error) {
	if fd == 0 {
		// sing-tun reserves zero for creating an interface itself.
		duplicate, err := unix.FcntlInt(0, unix.F_DUPFD_CLOEXEC, 1)
		_ = unix.Close(0)
		if err != nil {
			return -1, nil, err
		}
		fd = duplicate
	}

	file := os.NewFile(uintptr(fd), "tun")
	pending.Store(fd, file)
	return fd, file, nil
}

func Adopt(fd int) *os.File {
	if file, ok := pending.LoadAndDelete(fd); ok {
		return file.(*os.File)
	}
	return os.NewFile(uintptr(fd), "tun")
}

func Forget(fd int, file *os.File) {
	pending.CompareAndDelete(fd, file)
}
