package main

import (
	"context"
	"errors"
	"io"
	"os"
	"sync"
	"unsafe"

	C "github.com/metacubex/mihomo/constant"
	"github.com/metacubex/mihomo/log"
	"golang.org/x/sync/semaphore"

	"cfa/native/app"
	"cfa/native/panicguard"
	"cfa/native/tun"
	"cfa/native/tunfd"
	"cfa/native/tunnel"
	"cfa/native/tunrecovery"
)

// The JNI side of the tunnel, set in tun.go. This file has no cgo, so the swap below can be tested on a computer,
// where bridge.h does not build.
var (
	bridgeMarkSocket     func(callback unsafe.Pointer, fd int) bool
	bridgeQuerySocketUid func(callback unsafe.Pointer, protocol int, source, target string) int
	bridgeRelease        func(callback unsafe.Pointer)
	tunStart             = tun.Start
)

var rTunLock sync.Mutex
var rTun *remoteTun

type remoteTun struct {
	listenerRecovery *tunrecovery.Generation
	closer           io.Closer
	callback         unsafe.Pointer

	closed      bool
	replacement *remoteTun
	limit       *semaphore.Weighted
}

// A caller that picked an outgoing callback can follow a handover, but only until this VPN stops.
// The returned callback holds one permit so JNI can use it while a swap waits to release it.
func (t *remoteTun) acquireCallback() *remoteTun {
	for t != nil {
		_ = t.limit.Acquire(context.Background(), 1)
		if !t.closed {
			return t
		}
		replacement := t.replacement
		t.limit.Release(1)
		t = replacement
	}
	return nil
}

func (t *remoteTun) markSocket(fd int) (err error) {
	defer panicguard.Recover("markSocket", func(failure error) { err = failure })
	callback := t.acquireCallback()
	if callback == nil {
		return errors.New("tun callback closed")
	}
	defer callback.limit.Release(1)

	if !bridgeMarkSocket(callback.callback, fd) {
		return errors.New("socket protection failed")
	}
	return nil
}

func (t *remoteTun) querySocketUid(protocol int, source, target string) (uid int) {
	defer panicguard.Recover("querySocketUid", func(error) { uid = -1 })
	callback := t.acquireCallback()
	if callback == nil {
		return -1
	}
	defer callback.limit.Release(1)

	return bridgeQuerySocketUid(callback.callback, protocol, source, target)
}

// close drains JNI calls before releasing their reference. Queued callers can use a replacement
// during stack cleanup, or fail closed during stop while Android may still route into the TUN.
func (t *remoteTun) close(replacement *remoteTun) {
	t.listenerRecovery.Retire()
	_ = t.limit.Acquire(context.Background(), 4)
	if t.closed {
		t.limit.Release(4)
		return
	}
	t.replacement = replacement
	t.closed = true
	t.limit.Release(4)
	defer bridgeRelease(t.callback)

	if t.closer != nil {
		_ = t.closer.Close()
		// The old stack has stopped accepting packets and the next stack has not started yet.
		tunnel.CloseTunConnections()
	}
}

// protectEarly hands the core the VPN service's protect callback before its first establish(): the interface is up
// from establish(), the tunnel's own callbacks come with startTun, and a core socket dialed in between went into the
// tunnel and back into the core (F-414). Android lets the prepared VPN app protect with no interface yet (F-416). Kept
// as a tunnel with nothing to close, so startTun swaps from it as from any tunnel and stopTun releases it, a start
// whose establish() failed included; «tunnel up» waits for startTun. A no-op if a tunnel or a hand-over is in place.
func protectEarly(callback unsafe.Pointer) {
	rTunLock.Lock()
	defer rTunLock.Unlock()

	if rTun != nil {
		bridgeRelease(callback)
		return
	}

	rTun = &remoteTun{callback: callback, limit: semaphore.NewWeighted(4)}
	app.ApplyTunContext(rTun.markSocket, rTun.querySocketUid)
}

// swapTun replaces the running tunnel or the early protection, if any, with a tunnel on fd. The callbacks go straight
// from the old ones to the new; the no-op is set only when no tunnel is left.
func swapTun(fd int, stack, congestion, gateway, portal, dns string, callback unsafe.Pointer) bool {
	rTunLock.Lock()
	defer rTunLock.Unlock()

	remote := &remoteTun{callback: callback, limit: semaphore.NewWeighted(4)}
	handedOff := false
	var descriptor *os.File
	defer func() {
		if !handedOff {
			remote.close(nil)
			if descriptor != nil {
				_ = descriptor.Close()
			}
			// After the fd: until it closes, the interface is up and takes unprotected sockets.
			app.ApplyTunContext(nil, nil)
			app.SetTunRunning(false)
		}
	}()

	var descriptorErr error
	if fd >= 0 {
		fd, descriptor, descriptorErr = tunfd.Register(fd)
		if descriptor != nil {
			defer tunfd.Forget(fd, descriptor)
		}
	}

	app.ApplyTunContext(remote.markSocket, remote.querySocketUid)
	if previous := rTun; previous != nil {
		rTun = nil
		previous.close(remote)
	}
	if descriptorErr != nil {
		log.Errorln("TUN: register descriptor: %v", descriptorErr)
		return false
	}

	if fd >= 0 && tun.StackType(stack) == C.TunSystem {
		remote.listenerRecovery = tunrecovery.Register(fd, log.Warnln)
		defer tunrecovery.Forget(fd)
	}
	closer, err := tunStart(fd, stack, congestion, gateway, portal, dns)
	if err != nil {
		return false
	}

	remote.closer = closer
	app.SetTunRunning(true)

	rTun = remote
	handedOff = true
	remote.listenerRecovery.Activate()

	return true
}

func closeTun() {
	rTunLock.Lock()
	defer rTunLock.Unlock()

	if rTun != nil {
		rTun.close(nil)
		rTun = nil
		app.ApplyTunContext(nil, nil)
		app.SetTunRunning(false)
	}
}

func setTunListenerRecoveryPaused(paused bool) {
	rTunLock.Lock()
	defer rTunLock.Unlock()
	if rTun != nil {
		if paused {
			rTun.listenerRecovery.Pause()
		} else {
			rTun.listenerRecovery.Activate()
		}
	}
}
