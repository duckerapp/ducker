package tunnel

import (
	"fmt"
	"reflect"
	"testing"
)

func TestTrimClosedConnectionsClearsDiscardedRows(t *testing.T) {
	const excess = 3
	history := make([]Connection, keepClosed+excess)
	for i := range history {
		history[i] = Connection{
			ID:     fmt.Sprintf("connection-%d", i),
			Chain:  []string{"node"},
			Closed: true,
		}
	}

	if got := trimClosedConnections(history[:keepClosed]); len(got) != keepClosed || got[0].ID != "connection-0" {
		t.Fatal("history at the limit changed")
	}
	want := append([]Connection(nil), history[excess:]...)
	got := trimClosedConnections(history)
	if !reflect.DeepEqual(got, want) {
		t.Fatal("visible history changed beyond removing the oldest entries")
	}
	for i, row := range history[:excess] {
		if !reflect.DeepEqual(row, Connection{}) {
			t.Errorf("discarded row %d still contains data", i)
		}
	}
}
