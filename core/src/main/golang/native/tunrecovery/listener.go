package tunrecovery

import (
	"context"
	"errors"
	"net"
	"sync"
	"syscall"
	"time"
)

const (
	fastAttempts      = 2
	firstRetryDelay   = 50 * time.Millisecond
	maxRetryDelay     = 3 * time.Second
	stableListenTime  = 30 * time.Second
	recoveryLogPeriod = 5 * time.Second
)

type listener struct {
	generation *Generation
	ctx        context.Context
	cancel     context.CancelFunc
	config     net.ListenConfig
	family     string
	addr       *net.TCPAddr

	mu              sync.Mutex
	current         net.Listener
	cookie          uint64
	closed          bool
	attempts        int
	backoff         time.Duration
	lastRebind      time.Time
	lastFailureLog  time.Time
	lastRecoveryLog time.Time
}

// Wrap is used only by the system stack's single accept loop for this family.
func (g *Generation) Wrap(ctx context.Context, socket net.Listener, config net.ListenConfig, family string) net.Listener {
	if g == nil {
		return socket
	}
	address, ok := socket.Addr().(*net.TCPAddr)
	if !ok {
		return socket
	}
	cookie, _, err := inspect(socket)
	if err != nil || cookie == 0 {
		return socket
	}
	ctx, cancel := context.WithCancel(ctx)
	return &listener{
		generation: g, ctx: ctx, cancel: cancel, config: config, family: family,
		addr: address, current: socket, cookie: cookie,
	}
}

func (l *listener) Addr() net.Addr { return l.addr }

func (l *listener) Close() error {
	l.mu.Lock()
	defer l.mu.Unlock()
	if l.closed {
		return net.ErrClosed
	}
	l.closed = true
	l.cancel()
	socket := l.current
	l.current, l.cookie = nil, 0
	if socket == nil {
		return nil
	}
	return socket.Close()
}

func (l *listener) Accept() (net.Conn, error) {
	for {
		l.mu.Lock()
		socket := l.current
		l.mu.Unlock()
		if socket == nil {
			return nil, net.ErrClosed
		}

		conn, err := socket.Accept()
		if !errors.Is(err, syscall.EINVAL) || !l.restore(socket) {
			return conn, err
		}
	}
}

func (l *listener) restore(stale net.Listener) bool {
	lostAt := time.Now()
	if !l.lockActiveUntil(time.Time{}) {
		return false
	}
	removed := l.removeDisabledSocket(stale, lostAt)
	retryAt := lostAt.Add(l.backoff)
	l.unlock()
	if !removed {
		return false
	}

	for l.lockActiveUntil(retryAt) {
		reopened := l.rebind()
		retryAt = time.Now().Add(l.backoff)
		l.unlock()
		if reopened {
			return true
		}
	}
	return false
}

// lockActiveUntil returns with both locks held on success. A bind and a phase
// change are serialized, while a pause leaves the original retry deadline intact.
func (l *listener) lockActiveUntil(deadline time.Time) bool {
	g := l.generation
	for {
		g.mu.Lock()
		l.mu.Lock()
		if g.phase == retired || l.ctx.Err() != nil {
			l.unlock()
			return false
		}
		waitUntil := time.Time{}
		if g.phase == active {
			if time.Until(deadline) <= 0 {
				return true
			}
			waitUntil = deadline
		}
		changed := g.changed
		l.unlock()
		if !l.wait(changed, waitUntil) {
			return false
		}
	}
}

func (l *listener) unlock() {
	l.mu.Unlock()
	l.generation.mu.Unlock()
}

func (l *listener) wait(changed <-chan struct{}, deadline time.Time) bool {
	var elapsed <-chan time.Time
	if !deadline.IsZero() {
		timer := time.NewTimer(time.Until(deadline))
		defer timer.Stop()
		elapsed = timer.C
	}
	select {
	case <-changed:
		return true
	case <-elapsed:
		return true
	case <-l.ctx.Done():
		return false
	}
}

func (l *listener) removeDisabledSocket(stale net.Listener, lostAt time.Time) bool {
	if l.current != stale {
		return false
	}
	cookie, listening, err := inspect(stale)
	if err != nil || cookie != l.cookie || listening {
		return false
	}
	if !l.lastRebind.IsZero() && lostAt.Sub(l.lastRebind) >= stableListenTime {
		l.attempts, l.backoff = 0, 0
	}
	if l.attempts < fastAttempts {
		l.report("same socket lost LISTEN (EINVAL), retry in %s", l.backoff)
	}
	l.current, l.cookie = nil, 0
	if err := stale.Close(); err != nil {
		l.report("close of disabled socket failed (%T)", err)
	}
	return true
}

func (l *listener) rebind() bool {
	l.attempts++
	l.backoff *= 2
	if l.backoff == 0 {
		l.backoff = firstRetryDelay
	} else if l.backoff > maxRetryDelay {
		l.backoff = maxRetryDelay
	}
	// The address is numeric, and the previous port remains in the TUN's NAT rewrite.
	next, err := l.config.Listen(l.ctx, l.family, l.addr.String())
	if err != nil {
		l.reportRepeated(&l.lastFailureLog, "rebind attempt %d failed (%T), retry in %s", l.attempts, err, l.backoff)
		return false
	}
	cookie, listening, err := inspect(next)
	if err != nil || cookie == 0 || !listening {
		_ = next.Close()
		l.reportRepeated(&l.lastFailureLog, "rebind attempt %d lost LISTEN, retry in %s", l.attempts, l.backoff)
		return false
	}
	l.current, l.cookie = next, cookie
	l.lastRebind = time.Now()
	l.reportRepeated(&l.lastRecoveryLog, "recovered (attempt %d)", l.attempts)
	return true
}

func (l *listener) reportRepeated(last *time.Time, format string, args ...any) {
	if l.attempts > fastAttempts {
		now := time.Now()
		if now.Sub(*last) < recoveryLogPeriod {
			return
		}
		*last = now
	}
	l.report(format, args...)
}

// report is called with the generation lock held to capture the phase at the event.
func (l *listener) report(format string, args ...any) {
	g := l.generation
	if g.log != nil {
		fields := []any{g.id, g.phase, l.family, l.addr.Port}
		g.log("[APP] TUN TCP listener generation=%d phase=%s family=%s port=%d: "+format, append(fields, args...)...)
	}
}
