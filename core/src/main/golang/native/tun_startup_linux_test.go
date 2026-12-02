package main

import (
	"errors"
	"io"
	"net"
	"net/netip"
	"os"
	"strconv"
	"testing"
	"unsafe"

	"cfa/native/app"
	"cfa/native/tun"
	_ "github.com/metacubex/mihomo/dns" // Initializes the system resolver used by a successful start.
	singtun "github.com/metacubex/sing-tun"
	"golang.org/x/sys/unix"
)

func TestTunSwapCleansUpAfterIPv6BindFailure(t *testing.T) {
	const gateway = "127.0.0.42/8,2001:db8:4210::1/64"
	address := netip.MustParseAddr("127.0.0.42")
	before := tcpListenersAt(t, address)
	fd := testTunDescriptor(t)

	var released int
	stubTunBridge(t)
	bridgeRelease = func(unsafe.Pointer) { released++ }
	var startErr error
	tunStart = func(fd int, stack, congestion, gateway, portal, dns string) (io.Closer, error) {
		closer, err := tun.Start(fd, stack, congestion, gateway, portal, dns)
		startErr = err
		return closer, err
	}

	if swapTun(fd, "system", "", gateway, "", "", nil) {
		t.Fatal("started without the configured IPv6 address")
	}
	var bindErr *net.OpError
	if !errors.As(startErr, &bindErr) || bindErr.Net != "tcp6" {
		t.Fatalf("expected failure after reaching the IPv6 listener, got %v", startErr)
	}
	if after := tcpListenersAt(t, address); after != before {
		t.Errorf("IPv4 listener count after failed IPv6 bind = %d, want %d", after, before)
	}
	if _, err := unix.FcntlInt(uintptr(fd), unix.F_GETFD, 0); !errors.Is(err, unix.EBADF) {
		t.Errorf("failed attach left the TUN descriptor open: %v", err)
	}
	if released != 1 || rTun != nil || app.TunRunning() {
		t.Fatal("failed attach must release the callback and leave no running tunnel")
	}
}

func TestTunSwapClosesBothListenersOnStop(t *testing.T) {
	address4, address6 := netip.MustParseAddr("127.0.0.42"), netip.IPv6Loopback()
	before4, before6 := tcpListenersAt(t, address4), tcpListenersAt(t, address6)
	device, err := unix.Socketpair(unix.AF_UNIX, unix.SOCK_STREAM|unix.SOCK_CLOEXEC|unix.SOCK_NONBLOCK, 0)
	if err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() { _ = unix.Close(device[1]) })
	stubTunBridge(t)
	tunStart = tun.Start

	if !swapTun(device[0], "system", "", "127.0.0.42/8,::1/126", "", "", nil) {
		t.Fatal("dual-stack startup failed")
	}
	if tcpListenersAt(t, address4) != before4+1 || tcpListenersAt(t, address6) != before6+1 {
		t.Fatal("expected one new listener per family")
	}
	closeTun()
	if tcpListenersAt(t, address4) != before4 || tcpListenersAt(t, address6) != before6 {
		t.Fatal("listeners remained open after stop")
	}
	if _, err := unix.FcntlInt(uintptr(device[0]), unix.F_GETFD, 0); !errors.Is(err, unix.EBADF) {
		t.Fatalf("stop left the tunnel descriptor open: %v", err)
	}
}

func TestTunSwapClosesDescriptorBeforeAdoption(t *testing.T) {
	fd := testTunDescriptor(t)
	stubTunBridge(t)
	tunStart = tun.Start
	if swapTun(fd, "system", "", "invalid-prefix", "", "", nil) {
		t.Fatal("tunnel started with an invalid prefix")
	}
	if _, err := unix.FcntlInt(uintptr(fd), unix.F_GETFD, 0); !errors.Is(err, unix.EBADF) {
		t.Fatalf("unadopted descriptor was not closed: %v", err)
	}
}

func TestTunSwapLeavesReusedDescriptorOpenAfterAdoption(t *testing.T) {
	fd, other := testTunDescriptor(t), testTunDescriptor(t)
	stubTunBridge(t)
	tunStart = func(fd int, _, _, _, _, _ string) (io.Closer, error) {
		adopted, err := singtun.New(singtun.Options{
			FileDescriptor: fd,
			DNSMode:        singtun.DNSModeDisabled,
		})
		if err != nil {
			t.Fatal(err)
		}
		if err := adopted.Close(); err != nil {
			t.Fatal(err)
		}
		if err := unix.Dup3(other, fd, unix.O_CLOEXEC); err != nil {
			t.Fatal(err)
		}
		return nil, errors.New("attach failed after sing-tun cleanup")
	}
	if swapTun(fd, "system", "", "", "", "", nil) {
		t.Fatal("attach failure was lost")
	}
	if _, err := unix.FcntlInt(uintptr(fd), unix.F_GETFD, 0); err != nil {
		t.Fatalf("failure cleanup closed the new descriptor owner: %v", err)
	}
}

func testTunDescriptor(t *testing.T) int {
	t.Helper()
	fd, err := unix.Open("/dev/null", unix.O_RDONLY|unix.O_CLOEXEC, 0)
	if err != nil {
		t.Fatal(err)
	}
	// Reserve a number above ordinary low descriptors for deterministic reuse tests.
	duplicate, err := unix.FcntlInt(uintptr(fd), unix.F_DUPFD_CLOEXEC, 128)
	_ = unix.Close(fd)
	if err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() { _ = unix.Close(duplicate) })
	return duplicate
}

func stubTunBridge(t *testing.T) {
	t.Helper()
	bridgeMarkSocket = func(unsafe.Pointer, int) bool { return false }
	bridgeQuerySocketUid = func(unsafe.Pointer, int, string, string) int { return -1 }
	bridgeRelease = func(unsafe.Pointer) {}
	t.Cleanup(closeTun)
}

func tcpListenersAt(t *testing.T, address netip.Addr) int {
	t.Helper()
	entries, err := os.ReadDir("/proc/self/fd")
	if err != nil {
		t.Fatal(err)
	}
	count := 0
	for _, entry := range entries {
		fd, err := strconv.Atoi(entry.Name())
		if err != nil {
			continue
		}
		if listening, err := unix.GetsockoptInt(fd, unix.SOL_SOCKET, unix.SO_ACCEPTCONN); err != nil || listening != 1 {
			continue
		}
		socket, _ := unix.Getsockname(fd)
		var bound netip.Addr
		switch socket := socket.(type) {
		case *unix.SockaddrInet4:
			bound = netip.AddrFrom4(socket.Addr)
		case *unix.SockaddrInet6:
			bound = netip.AddrFrom16(socket.Addr)
		}
		if bound == address {
			count++
		}
	}
	return count
}
