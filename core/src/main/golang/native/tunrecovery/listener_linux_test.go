package tunrecovery

import (
	"context"
	"errors"
	"net"
	"strings"
	"sync/atomic"
	"syscall"
	"testing"
	"time"

	"golang.org/x/sys/unix"
)

func TestRecoverSamePortAfterListeningSocketShutdown(t *testing.T) {
	for _, family := range []string{"tcp4", "tcp6"} {
		t.Run(family, func(t *testing.T) {
			l, initial, events := testListener(t, family)
			stopListening(t, initial)
			accepted := acceptResult(l)
			awaitEvent(t, events.recovered)
			second := currentListener(l)
			if second.Addr().String() != initial.Addr().String() {
				t.Fatalf("reopened at %s, expected %s", second.Addr(), initial.Addr())
			}
			client, err := net.DialTimeout(family, l.Addr().String(), time.Second)
			if err != nil {
				t.Fatal(err)
			}
			defer client.Close()
			if err := awaitEvent(t, accepted); err != nil {
				t.Fatal(err)
			}
		})
	}
}

func TestSecondRecoveryWaitsAndCanBeRetired(t *testing.T) {
	for _, retire := range []bool{false, true} {
		name := "second attempt succeeds"
		if retire {
			name = "retire during pause"
		}
		t.Run(name, func(t *testing.T) {
			l, initial, events := testListener(t, "tcp4")
			stopListening(t, initial)
			accepted := acceptResult(l)
			awaitEvent(t, events.recovered)

			second := currentListener(l)
			start := time.Now()
			stopListening(t, second)
			awaitEvent(t, events.waiting)
			if retire {
				l.generation.Retire()
				if err := awaitEvent(t, accepted); !errors.Is(err, syscall.EINVAL) {
					t.Fatalf("retired generation error = %v, want EINVAL", err)
				}
				if currentListener(l) != second {
					t.Fatal("retired generation changed the listener")
				}
				return
			}

			awaitEvent(t, events.recovered)
			if time.Since(start) < retryDelay {
				t.Fatal("second replacement did not wait")
			}
			third := currentListener(l)
			stopListening(t, third)
			if err := awaitEvent(t, accepted); !errors.Is(err, syscall.EINVAL) {
				t.Fatalf("retry limit error = %v, want EINVAL", err)
			}
			if currentListener(l) != third {
				t.Fatal("listener was replaced more than twice")
			}
		})
	}
}

func TestPausedHandoverResumesRecoveryOnRejection(t *testing.T) {
	l, initial, events := testListener(t, "tcp4")
	l.generation.Pause()
	stopListening(t, initial)
	accepted := acceptResult(l)
	select {
	case <-events.recovered:
		t.Fatal("listener replaced before Android decided the handover")
	case err := <-accepted:
		t.Fatalf("accept loop exited while handover was pending: %v", err)
	case <-time.After(retryDelay):
	}

	l.generation.Activate()
	awaitEvent(t, events.recovered)
	if currentListener(l).Addr().String() != initial.Addr().String() {
		t.Fatal("listener recovered on a different port")
	}
	client, err := net.DialTimeout("tcp4", l.Addr().String(), time.Second)
	if err != nil {
		t.Fatal(err)
	}
	defer client.Close()
	if err := awaitEvent(t, accepted); err != nil {
		t.Fatal(err)
	}
}

func TestRecoverySkipsLiveOrReusedSocket(t *testing.T) {
	for _, scenario := range []string{"listening", "different cookie"} {
		t.Run(scenario, func(t *testing.T) {
			l, socket, _ := testListener(t, "tcp4")
			if scenario == "different cookie" {
				stopListening(t, socket)
				l.cookie++
			}
			if l.restore(socket) || currentListener(l) != socket {
				t.Fatal("replaced a socket without confirmed ownership and loss of LISTEN")
			}
		})
	}
}

func TestSecondAttemptCanRetryBind(t *testing.T) {
	l, initial, events := testListener(t, "tcp4")
	var attempts atomic.Int32
	l.config.Control = func(string, string, syscall.RawConn) error {
		if attempts.Add(1) == 1 {
			return syscall.EADDRINUSE
		}
		return nil
	}
	stopListening(t, initial)
	accepted := acceptResult(l)
	awaitEvent(t, events.waiting)
	awaitEvent(t, events.recovered)
	if got := attempts.Load(); got != 2 {
		t.Fatalf("bind attempts = %d, want 2", got)
	}
	client, err := net.DialTimeout("tcp4", l.Addr().String(), time.Second)
	if err != nil {
		t.Fatal(err)
	}
	defer client.Close()
	if err := awaitEvent(t, accepted); err != nil {
		t.Fatal(err)
	}
}

type listenerEvents struct {
	waiting   chan struct{}
	recovered chan struct{}
}

func testListener(t *testing.T, family string) (*listener, net.Listener, listenerEvents) {
	t.Helper()
	address := "127.0.0.1:0"
	if family == "tcp6" {
		address = "[::1]:0"
	}
	socket, err := net.Listen(family, address)
	if family == "tcp6" && (errors.Is(err, syscall.EAFNOSUPPORT) || errors.Is(err, syscall.EADDRNOTAVAIL)) {
		t.Skip("host has no IPv6 loopback")
	}
	if err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() { _ = socket.Close() })
	events := listenerEvents{waiting: make(chan struct{}, 2), recovered: make(chan struct{}, 2)}
	generation := Register(-1, func(format string, _ ...any) {
		switch {
		case strings.Contains(format, "waiting to retry"):
			events.waiting <- struct{}{}
		case strings.Contains(format, "recovered on port"):
			events.recovered <- struct{}{}
		}
	})
	defer Forget(-1)
	checked, ok := generation.Wrap(context.Background(), socket, net.ListenConfig{}, family).(*listener)
	if !ok {
		t.Fatal("listener socket identity unavailable")
	}
	generation.Activate()
	t.Cleanup(func() {
		generation.Retire()
		_ = checked.Close()
	})
	return checked, socket, events
}

func currentListener(l *listener) net.Listener {
	l.mu.Lock()
	defer l.mu.Unlock()
	return l.current
}

func stopListening(t *testing.T, socket net.Listener) {
	t.Helper()
	raw, err := socket.(syscall.Conn).SyscallConn()
	if err != nil {
		t.Fatal(err)
	}
	var shutdownErr error
	if err := raw.Control(func(fd uintptr) { shutdownErr = unix.Shutdown(int(fd), unix.SHUT_RDWR) }); err != nil {
		t.Fatal(err)
	}
	if shutdownErr != nil {
		t.Fatal(shutdownErr)
	}
}

func acceptResult(l net.Listener) <-chan error {
	result := make(chan error, 1)
	go func() {
		conn, err := l.Accept()
		if conn != nil {
			_ = conn.Close()
		}
		result <- err
	}()
	return result
}

func awaitEvent[T any](t *testing.T, ch <-chan T) T {
	t.Helper()
	select {
	case event := <-ch:
		return event
	case <-time.After(3 * time.Second):
		t.Fatal("timed out waiting for listener recovery")
		var zero T
		return zero
	}
}
