package tunrecovery

import (
	"context"
	"errors"
	"fmt"
	"net"
	"strings"
	"sync/atomic"
	"syscall"
	"testing"
	"testing/synctest"
	"time"

	"golang.org/x/sys/unix"
)

func TestRecoverSamePortAfterThreeListeningSocketLosses(t *testing.T) {
	for _, family := range []string{"tcp4", "tcp6"} {
		t.Run(family, func(t *testing.T) {
			l, initial, logs := testListener(t, family)
			for attempt := 1; attempt <= 3; attempt++ {
				stale, cookie := currentSocket(l)
				stopListening(t, stale)
				accepted := acceptResult(l)
				line := awaitLog(t, logs, fmt.Sprintf("recovered (attempt %d)", attempt))
				prefix := fmt.Sprintf("[APP] TUN TCP listener generation=%d phase=active family=%s port=%d:",
					l.generation.id, family, l.addr.Port)
				if !strings.HasPrefix(line, prefix) {
					t.Fatalf("recovery log = %q, want prefix %q", line, prefix)
				}
				next, nextCookie := currentSocket(l)
				actualCookie, listening, err := inspect(next)
				if next == stale || !listening || err != nil || actualCookie != nextCookie || nextCookie == cookie {
					t.Fatalf("replacement has invalid socket identity or LISTEN state, inspect error = %v", err)
				}
				if next.Addr().String() != initial.Addr().String() {
					t.Fatalf("reopened at %s, expected %s", next.Addr(), initial.Addr())
				}
				dialAndAccept(t, l, accepted)
			}
			if got := initial.closes.Load(); got != 1 {
				t.Fatalf("original close count = %d, want 1", got)
			}
		})
	}
}

func TestPausedHandoverResumesRecoveryOnRejection(t *testing.T) {
	l, initial, logs := testListener(t, "tcp4")
	l.generation.Pause()
	stopListening(t, initial)
	accepted := acceptResult(l)
	assertAwaitingRecovery(t, logs, accepted, firstRetryDelay)
	if socket, _ := currentSocket(l); socket != initial {
		t.Fatal("original listener changed while handover was paused")
	}

	l.generation.Activate()
	awaitLog(t, logs, "recovered (attempt 1)")
	dialAndAccept(t, l, accepted)
}

func TestPausedRecoveryResumesAfterFailedBind(t *testing.T) {
	for _, family := range []string{"tcp4", "tcp6"} {
		t.Run(family, func(t *testing.T) {
			l, initial, logs := testListener(t, family)
			binds := failFirstBind(l)
			stopListening(t, initial)
			accepted := acceptResult(l)
			awaitLog(t, logs, "rebind attempt 1 failed")
			l.generation.Pause()
			assertAwaitingRecovery(t, logs, accepted, 2*firstRetryDelay)
			if socket, _ := currentSocket(l); socket != nil || binds.Load() != 1 || initial.closes.Load() != 1 {
				t.Fatal("paused recovery changed the socket after the failed bind")
			}

			l.generation.Activate()
			awaitLog(t, logs, "recovered (attempt 2)")
			dialAndAccept(t, l, accepted)
			if got := initial.closes.Load(); got != 1 {
				t.Fatalf("original close count = %d, want 1", got)
			}
		})
	}
}

func TestBackoffDeadlineSurvivesPause(t *testing.T) {
	for _, pauseTime := range []time.Duration{time.Second, 4 * time.Second} {
		t.Run(pauseTime.String(), func(t *testing.T) {
			synctest.Test(t, func(t *testing.T) {
				generation := Register(-1, nil)
				defer Forget(-1)
				generation.Activate()
				l := &listener{generation: generation, ctx: t.Context()}
				deadline := time.Now().Add(3 * time.Second)
				resumedAt := make(chan time.Time, 1)
				go func() {
					defer close(resumedAt)
					if l.lockActiveUntil(deadline) {
						resumedAt <- time.Now()
						l.unlock()
					}
				}()
				synctest.Wait()
				generation.Pause()
				time.Sleep(pauseTime)
				synctest.Wait()
				select {
				case <-resumedAt:
					t.Fatal("retry became eligible during the pause")
				default:
				}
				want := deadline
				if now := time.Now(); now.After(want) {
					want = now
				}
				generation.Activate()
				if got := awaitEvent(t, resumedAt); !got.Equal(want) {
					t.Fatalf("retry became eligible at %v, want %v", got, want)
				}
			})
		})
	}
}

func TestRecoveryCancellation(t *testing.T) {
	for _, stop := range []string{"retire", "close"} {
		for _, state := range []string{"paused before bind", "paused after failed bind", "backoff after failed bind"} {
			t.Run(stop+"/"+state, func(t *testing.T) {
				l, initial, logs := testListener(t, "tcp4")
				binds := failFirstBind(l)
				if state == "paused before bind" {
					l.generation.Pause()
				}
				stopListening(t, initial)
				accepted := acceptResult(l)
				var want int32
				if state == "paused before bind" {
					assertAwaitingRecovery(t, logs, accepted, firstRetryDelay)
				} else {
					awaitLog(t, logs, "rebind attempt 1 failed")
					want = 1
					if state == "paused after failed bind" {
						l.generation.Pause()
						assertAwaitingRecovery(t, logs, accepted, firstRetryDelay)
					}
				}

				if stop == "retire" {
					l.generation.Retire()
				} else if err := l.Close(); err != nil {
					t.Fatal(err)
				}
				if err := awaitEvent(t, accepted); !errors.Is(err, syscall.EINVAL) && !errors.Is(err, net.ErrClosed) {
					t.Fatalf("accept error = %v, want cancellation or original EINVAL", err)
				}
				if stop == "retire" {
					if err := l.Close(); err != nil {
						t.Fatal(err)
					}
				}
				if binds.Load() != want || initial.closes.Load() != 1 {
					t.Fatalf("binds = %d, want %d, original close count = %d, want 1",
						binds.Load(), want, initial.closes.Load())
				}
				select {
				case line := <-logs:
					t.Fatalf("unexpected recovery log: %s", line)
				default:
				}
			})
		}
	}
}

func TestStoppedWaitWakesWithoutAdvancingTime(t *testing.T) {
	for _, stop := range []string{"retire", "close"} {
		for _, pause := range []bool{false, true} {
			t.Run(fmt.Sprintf("%s/paused=%t", stop, pause), func(t *testing.T) {
				synctest.Test(t, func(t *testing.T) {
					generation := Register(-1, nil)
					defer Forget(-1)
					generation.Activate()
					if pause {
						generation.Pause()
					}
					ctx, cancel := context.WithCancel(t.Context())
					defer cancel()
					l := &listener{generation: generation, ctx: ctx, cancel: cancel}
					start := time.Now()
					stoppedAt := make(chan time.Time, 1)
					go func() {
						defer close(stoppedAt)
						if l.lockActiveUntil(start.Add(maxRetryDelay)) {
							l.unlock()
							return
						}
						stoppedAt <- time.Now()
					}()
					synctest.Wait()
					if stop == "retire" {
						generation.Retire()
					} else if err := l.Close(); err != nil {
						t.Fatal(err)
					}
					if got := awaitEvent(t, stoppedAt); !got.Equal(start) {
						t.Fatalf("wait stopped at %v, want %v", got, start)
					}
				})
			})
		}
	}
}

func TestRepeatedBindFailuresCapBackoffAndThrottleLogs(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		l, _, logs := testListener(t, "tcp4")
		l.config.Control = func(string, string, syscall.RawConn) error { return syscall.EADDRINUSE }
		if !l.lockActiveUntil(time.Time{}) {
			t.Fatal("generation was not active")
		}
		defer l.unlock()
		delays := []time.Duration{
			50 * time.Millisecond, 100 * time.Millisecond, 200 * time.Millisecond,
			400 * time.Millisecond, 800 * time.Millisecond, 1600 * time.Millisecond,
			maxRetryDelay, maxRetryDelay,
		}
		for _, want := range delays {
			if l.rebind() || l.backoff != want {
				t.Fatalf("backoff = %v, want failure with %v", l.backoff, want)
			}
		}
		if got := len(logs); got != 3 {
			t.Fatalf("failure logs = %d, want two fast attempts and one throttled report", got)
		}
		time.Sleep(recoveryLogPeriod)
		if l.rebind() || len(logs) != 4 {
			t.Fatal("repeat failure was not logged after the throttle period")
		}
	})
}

func TestStableListeningResetsBackoff(t *testing.T) {
	l, initial, logs := testListener(t, "tcp4")
	stopListening(t, initial)
	accepted := acceptResult(l)
	awaitLog(t, logs, "recovered (attempt 1)")
	l.mu.Lock()
	l.lastRebind = l.lastRebind.Add(-stableListenTime)
	rebound := l.current
	l.mu.Unlock()
	stopListening(t, rebound)
	awaitLog(t, logs, "recovered (attempt 1)")
	dialAndAccept(t, l, accepted)
}

func TestRecoverySkipsLiveOrReusedSocket(t *testing.T) {
	for _, scenario := range []string{"listening", "different cookie"} {
		t.Run(scenario, func(t *testing.T) {
			l, socket, logs := testListener(t, "tcp4")
			if scenario == "different cookie" {
				stopListening(t, socket)
				l.cookie++
			}
			reopened := l.restore(socket)
			current, _ := currentSocket(l)
			if reopened || current != socket || len(logs) != 0 {
				t.Fatal("recovery acted without confirmed ownership and loss of LISTEN")
			}
		})
	}
}

func TestGenerationIDChangesWhenFDIsReused(t *testing.T) {
	first := Register(-1, nil)
	Forget(-1)
	second := Register(-1, nil)
	defer Forget(-1)
	if first.id == second.id {
		t.Fatal("two generations share an ID")
	}
}

type countedListener struct {
	*net.TCPListener
	closes atomic.Int32
}

func (l *countedListener) Close() error {
	l.closes.Add(1)
	return l.TCPListener.Close()
}

func testListener(t *testing.T, family string) (*listener, *countedListener, <-chan string) {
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
	initial := &countedListener{TCPListener: socket.(*net.TCPListener)}
	logs := make(chan string, 16)
	generation := Register(-1, func(format string, args ...any) {
		logs <- fmt.Sprintf(format, args...)
	})
	defer Forget(-1)
	checked, ok := generation.Wrap(t.Context(), initial, net.ListenConfig{}, family).(*listener)
	if !ok {
		_ = initial.Close()
		t.Fatal("listener socket identity unavailable")
	}
	generation.Activate()
	t.Cleanup(func() {
		generation.Retire()
		_ = checked.Close()
	})
	return checked, initial, logs
}

func failFirstBind(l *listener) *atomic.Int32 {
	binds := new(atomic.Int32)
	l.config.Control = func(string, string, syscall.RawConn) error {
		if binds.Add(1) == 1 {
			return syscall.EADDRINUSE
		}
		return nil
	}
	return binds
}

func currentSocket(l *listener) (net.Listener, uint64) {
	l.mu.Lock()
	defer l.mu.Unlock()
	return l.current, l.cookie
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

func dialAndAccept(t *testing.T, l *listener, accepted <-chan error) {
	t.Helper()
	client, err := net.DialTimeout(l.family, l.Addr().String(), time.Second)
	if err != nil {
		t.Fatal(err)
	}
	defer client.Close()
	if err := awaitEvent(t, accepted); err != nil {
		t.Fatal(err)
	}
}

func assertAwaitingRecovery(t *testing.T, logs <-chan string, accepted <-chan error, duration time.Duration) {
	t.Helper()
	select {
	case line := <-logs:
		t.Fatalf("unwanted recovery log during pause: %s", line)
	case err := <-accepted:
		t.Fatalf("accept exited during pause: %v", err)
	case <-time.After(duration):
	}
}

func awaitLog(t *testing.T, logs <-chan string, contains string) string {
	t.Helper()
	timeout := time.NewTimer(3 * time.Second)
	defer timeout.Stop()
	for {
		select {
		case line := <-logs:
			if strings.Contains(line, contains) {
				return line
			}
		case <-timeout.C:
			t.Fatalf("timed out waiting for recovery log containing %q", contains)
		}
	}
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
