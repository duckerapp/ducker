package tunrecovery

import (
	"sync"
	"sync/atomic"
)

type phase string

const (
	pending phase = "pending"
	active  phase = "active"
	paused  phase = "paused"
	retired phase = "retired"
)

// generations associates an incoming fd with its generation while sing-tun constructs the stack.
var generations sync.Map
var generationIDs atomic.Uint64

type Generation struct {
	mu      sync.Mutex
	id      uint64
	phase   phase
	changed chan struct{}
	log     func(string, ...any)
}

func Register(fd int, log func(string, ...any)) *Generation {
	generation := &Generation{
		id: generationIDs.Add(1), phase: pending, changed: make(chan struct{}), log: log,
	}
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
		g.setPhase(active)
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
		g.setPhase(paused)
	}
}

func (g *Generation) Retire() {
	if g == nil {
		return
	}
	g.mu.Lock()
	defer g.mu.Unlock()
	if g.phase != retired {
		g.setPhase(retired)
	}
}

// setPhase wakes listeners so they can reassess a wait without resetting its deadline.
func (g *Generation) setPhase(next phase) {
	g.phase = next
	close(g.changed)
	g.changed = make(chan struct{})
}
