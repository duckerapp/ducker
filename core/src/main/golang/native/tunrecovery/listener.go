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
	maxReplacements = 2
	retryDelay      = 50 * time.Millisecond
)

type listener struct {
	generation *Generation
	ctx        context.Context
	config     net.ListenConfig
	family     string
	addr       *net.TCPAddr

	mu       sync.Mutex
	current  net.Listener
	cookie   uint64
	attempts int
	closed   bool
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
	return &listener{
		generation: g, ctx: ctx, config: config, family: family,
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
	if l.current == nil {
		return nil
	}
	return l.current.Close()
}

func (l *listener) Accept() (net.Conn, error) {
	for {
		l.mu.Lock()
		socket := l.current
		closed := l.closed
		l.mu.Unlock()
		if closed || socket == nil {
			return nil, net.ErrClosed
		}

		conn, err := socket.Accept()
		if !errors.Is(err, syscall.EINVAL) || !l.restore(socket) {
			return conn, err
		}
	}
}

func (l *listener) restore(stale net.Listener) bool {
	for {
		l.mu.Lock()
		attempts := l.attempts
		l.mu.Unlock()
		if attempts >= maxReplacements {
			l.generation.report("%s: recovery limit reached", l.family)
			return false
		}
		if attempts > 0 {
			l.generation.report("%s: waiting to retry listener recovery", l.family)
			if !l.waitRetry() {
				return false
			}
		}
		reopened, retry := l.replace(stale)
		if !retry {
			return reopened
		}
		// The first attempt has closed the stale socket. A retry only binds again.
		stale = nil
	}
}

func (l *listener) waitRetry() bool {
	timer := time.NewTimer(retryDelay)
	defer timer.Stop()
	select {
	case <-timer.C:
		return true
	case <-l.generation.stopped:
		return false
	case <-l.ctx.Done():
		return false
	}
}

func (l *listener) replace(stale net.Listener) (reopened, retry bool) {
	generation := l.generation
	generation.mu.Lock()
	for generation.phase == pending || generation.phase == paused {
		ready := generation.ready
		generation.mu.Unlock()
		select {
		case <-ready:
		case <-l.ctx.Done():
			return false, false
		}
		generation.mu.Lock()
	}
	defer generation.mu.Unlock()
	if generation.phase != active || l.ctx.Err() != nil {
		return false, false
	}

	l.mu.Lock()
	defer l.mu.Unlock()
	if l.closed || l.current != stale || l.attempts >= maxReplacements {
		return false, false
	}
	if stale != nil {
		cookie, listening, err := inspect(stale)
		if err != nil || cookie != l.cookie || listening {
			generation.report("%s: EINVAL with no confirmed loss of LISTEN", l.family)
			return false, false
		}
		generation.report("%s: same socket lost LISTEN (EINVAL)", l.family)
		if err := stale.Close(); err != nil {
			generation.report("%s: close of disabled socket failed (%T)", l.family, err)
			return false, false
		}
		l.current = nil
	}

	l.attempts++
	// The address is numeric, and the previous port remains in the TUN's NAT rewrite.
	next, err := l.config.Listen(l.ctx, l.family, l.addr.String())
	if err != nil {
		generation.report("%s: rebind attempt %d failed (%T)", l.family, l.attempts, err)
		return false, true
	}
	cookie, listening, err := inspect(next)
	if err != nil || cookie == 0 || !listening {
		_ = next.Close()
		generation.report("%s: rebind attempt %d lost LISTEN", l.family, l.attempts)
		return false, true
	}
	l.current, l.cookie = next, cookie
	generation.report("%s: recovered on port %d (attempt %d)", l.family, l.addr.Port, l.attempts)
	return true, false
}
