package tunrecovery

import "sync"

type phase uint8

const (
	pending phase = iota
	active
	paused
	retired
)

// generations associates an incoming fd with its generation while sing-tun constructs the stack.
var generations sync.Map

type Generation struct {
	mu      sync.Mutex
	phase   phase
	ready   chan struct{}
	stopped chan struct{}
	log     func(string, ...any)
}

func Register(fd int, log func(string, ...any)) *Generation {
	generation := &Generation{ready: make(chan struct{}), stopped: make(chan struct{}), log: log}
	generations.Store(fd, generation)
	return generation
}

func Forget(fd int) {
	generations.Delete(fd)
}

func ForFD(fd int) *Generation {
	value, _ := generations.Load(fd)
	generation, _ := value.(*Generation)
	return generation
}

func (g *Generation) Activate() {
	if g == nil {
		return
	}
	g.mu.Lock()
	defer g.mu.Unlock()
	if g.phase == pending || g.phase == paused {
		g.phase = active
		close(g.ready)
	}
}

// Pause blocks any new rebind while Android decides whether to replace the TUN.
func (g *Generation) Pause() {
	if g == nil {
		return
	}
	g.mu.Lock()
	defer g.mu.Unlock()
	if g.phase == active {
		g.phase = paused
		g.ready = make(chan struct{})
	}
}

func (g *Generation) Retire() {
	if g == nil {
		return
	}
	g.mu.Lock()
	defer g.mu.Unlock()
	switch g.phase {
	case retired:
		return
	case pending, paused:
		close(g.ready)
	}
	g.phase = retired
	close(g.stopped)
}

func (g *Generation) report(format string, args ...any) {
	if g.log != nil {
		g.log("[APP] TUN TCP listener "+format, args...)
	}
}
