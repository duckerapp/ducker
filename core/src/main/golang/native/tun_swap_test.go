package main

import (
	"errors"
	"io"
	"sync"
	"sync/atomic"
	"testing"
	"time"
	"unsafe"

	"cfa/native/app"
)

type testTunCloser func() error

func (fn testTunCloser) Close() error { return fn() }

func TestTunSwapKeepsProtectionWhilePreviousStackCloses(t *testing.T) {
	first, second := unsafe.Pointer(new(int)), unsafe.Pointer(new(int))
	var released atomic.Int32
	bridgeRelease = func(unsafe.Pointer) { released.Add(1) }
	bridgeMarkSocket = func(callback unsafe.Pointer, fd int) bool {
		return callback == second && fd != 42
	}
	bridgeQuerySocketUid = func(callback unsafe.Pointer, _ int, _, _ string) int {
		if callback == second {
			return 123
		}
		return -1
	}

	closeStarted, finishClose := make(chan struct{}), make(chan struct{})
	var finishCloseOnce sync.Once
	unblockClose := func() { finishCloseOnce.Do(func() { close(finishClose) }) }
	tunStart = func(fd int, _, _, _, _, _ string) (io.Closer, error) {
		switch fd {
		case -1:
			return testTunCloser(func() error {
				close(closeStarted)
				<-finishClose
				return nil
			}), nil
		case -2:
			return io.NopCloser(nil), nil
		default:
			return nil, errors.New("no tun")
		}
	}

	if !swapTun(-1, "system", "", "", "", "", first) {
		t.Fatal("baseline start failed")
	}
	previous := rTun
	swapped := make(chan bool, 1)
	go func() { swapped <- swapTun(-2, "system", "", "", "", "", second) }()
	defer closeTun()
	defer unblockClose()

	select {
	case <-closeStarted:
	case <-time.After(3 * time.Second):
		t.Fatal("handover did not start closing the previous stack")
	}
	checked := make(chan error, 1)
	go func() {
		if err := app.MarkSocket(1); err != nil {
			checked <- err
			return
		}
		if err := previous.markSocket(1); err != nil {
			checked <- err
			return
		}
		if uid := previous.querySocketUid(6, "", ""); uid != 123 {
			checked <- errors.New("retained UID callback did not use the replacement")
			return
		}
		checked <- previous.markSocket(42)
	}()
	select {
	case err := <-checked:
		if err == nil || err.Error() != "socket protection failed" {
			t.Fatalf("expected the replacement's protection error, got %v", err)
		}
	case <-time.After(3 * time.Second):
		t.Fatal("protection waited for the previous stack to close")
	}
	unblockClose()
	if !<-swapped {
		t.Fatal("replacement failed")
	}
	if released.Load() != 1 {
		t.Fatal("previous callback must be released once")
	}

	if swapTun(-3, "system", "", "", "", "", unsafe.Pointer(new(int))) {
		t.Fatal("expected attach failure")
	}
	if err := previous.markSocket(1); err == nil || err.Error() != "tun callback closed" {
		t.Fatalf("retained callback after failed attach = %v", err)
	}
	if app.TunRunning() || app.MarkSocket(1) != nil || released.Load() != 3 {
		t.Fatal("failed attach must release callbacks and return to the stopped state")
	}

	protectEarly(second)
	if err := previous.markSocket(1); err == nil {
		t.Fatal("retained callback reached a later VPN session")
	}
	closeTun()
	if released.Load() != 4 {
		t.Fatal("stop must release the early callback once")
	}
}

// Run on a computer file by file, from core/src/foss/golang, with app/dns.go replaced by a stub through -overlay:
// go test -race -tags foss,with_gvisor,cmfa ../../main/golang/native/tun_swap.go ../../main/golang/native/tun_swap_test.go
func TestTunSwapNeverLeavesSocketsUnprotected(t *testing.T) {
	// A live tunnel's protection fails here, so only the stopped tunnel's no-op answers success.
	bridgeMarkSocket = func(unsafe.Pointer, int) bool { return false }
	bridgeQuerySocketUid = func(unsafe.Pointer, int, string, string) int { return -1 }
	bridgeRelease = func(unsafe.Pointer) {}
	tunStart = func(int, string, string, string, string, string) (io.Closer, error) { return io.NopCloser(nil), nil }

	if !swapTun(-1, "system", "", "", "", "", nil) {
		t.Fatal("start failed")
	}

	var unprotected atomic.Int32
	stop := make(chan struct{})
	done := make(chan struct{})
	go func() {
		defer close(done)

		for {
			select {
			case <-stop:
				return
			default:
				if app.MarkSocket(-1) == nil || !app.TunRunning() {
					unprotected.Add(1)
				}
			}
		}
	}()

	for i := 0; i < 1000; i++ {
		swapTun(-1, "system", "", "", "", "", nil)
	}

	close(stop)
	<-done

	if n := unprotected.Load(); n != 0 {
		t.Fatalf("%d answers of a stopped tunnel during swaps", n)
	}

	closeTun()
	if app.TunRunning() || app.MarkSocket(-1) != nil {
		t.Fatal("a stopped tunnel must answer as stopped")
	}

	swapTun(-1, "system", "", "", "", "", nil)
	tunStart = func(int, string, string, string, string, string) (io.Closer, error) { return nil, errors.New("no tun") }
	if swapTun(-1, "system", "", "", "", "", nil) || rTun != nil || app.TunRunning() {
		t.Fatal("a failed start must leave no tunnel and the stopped answers")
	}
}

// From the hand-over before the first establish() to the stop no answer is the no-op's, «tunnel up» only from
// startTun, and every callback is released once: after a start, after a start whose establish() failed (no startTun)
// and after a hand-over made while a tunnel runs (F-414).
func TestProtectEarlyUntilStop(t *testing.T) {
	released := map[unsafe.Pointer]int{}
	var handed []unsafe.Pointer
	callback := func() unsafe.Pointer {
		p := unsafe.Pointer(new(int))
		handed = append(handed, p)
		return p
	}
	bridgeMarkSocket = func(unsafe.Pointer, int) bool { return false }
	bridgeQuerySocketUid = func(unsafe.Pointer, int, string, string) int { return -1 }
	bridgeRelease = func(p unsafe.Pointer) { released[p]++ } // called under rTunLock only
	tunStart = func(int, string, string, string, string, string) (io.Closer, error) { return io.NopCloser(nil), nil }

	// Odd while a callback must answer: a reader counts a no-op answer only if no change fell inside its call.
	var phase atomic.Int64
	var unprotected atomic.Int32
	stop := make(chan struct{})
	done := make(chan struct{})
	go func() {
		defer close(done)

		for {
			select {
			case <-stop:
				return
			default:
				before := phase.Load()
				answer := app.MarkSocket(-1)
				if before%2 == 1 && phase.Load() == before && answer == nil {
					unprotected.Add(1)
				}
			}
		}
	}()

	for i := 0; i < 500; i++ {
		protectEarly(callback())
		phase.Add(1)
		if app.TunRunning() || app.MarkSocket(-1) == nil {
			t.Fatal("after the hand-over: tunnel up before startTun, or the no-op")
		}
		if i%5 == 0 { // establish() failed: no startTun, the stop clears the hand-over
			phase.Add(1)
			closeTun()
			if rTun != nil || app.MarkSocket(-1) != nil {
				t.Fatal("the stop left the hand-over")
			}
			continue
		}
		if i%7 == 0 { // the core failed to start on the fd: no tunnel, the no-op
			phase.Add(1)
			start := tunStart
			tunStart = func(int, string, string, string, string, string) (io.Closer, error) { return nil, errors.New("no tun") }
			if swapTun(-1, "system", "", "", "", "", callback()) || rTun != nil || app.TunRunning() {
				t.Fatal("a failed start must leave no tunnel")
			}
			tunStart = start
			continue
		}
		swapTun(-1, "system", "", "", "", "", callback())
		if !app.TunRunning() {
			t.Fatal("tunnel down after startTun")
		}
		protectEarly(callback()) // a tunnel runs: nothing changes
		swapTun(-1, "system", "", "", "", "", callback())
		phase.Add(1)
		closeTun()
	}

	close(stop)
	<-done

	if n := unprotected.Load(); n != 0 {
		t.Fatalf("%d answers of the no-op between the hand-over and the stop", n)
	}
	if app.TunRunning() || app.MarkSocket(-1) != nil || rTun != nil {
		t.Fatal("a stop must leave the no-op and no tunnel")
	}
	for _, p := range handed {
		if released[p] != 1 {
			t.Fatalf("a callback released %d times", released[p])
		}
	}
}
