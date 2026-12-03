package com.github.kr328.clash.ui.home

import com.github.kr328.clash.ui.proxy.NodeState

/** One query's matching positions in the group's displayed order. */
internal class NodePickerSearch(private val query: String) {
    private var previous: List<NodeState> = emptyList()
    private var positions = IntArray(0)

    fun matchingPositions(nodes: List<NodeState>): IntArray {
        if (previous === nodes) return positions

        val sameOrder = previous.size == nodes.size && nodes.indices.all { index ->
            val old = previous[index]
            val node = nodes[index]
            old === node || (old.name == node.name && old.type == node.type)
        }
        if (!sameOrder) {
            val matches = IntArray(nodes.size)
            var count = 0
            nodes.forEachIndexed { index, node ->
                if (node.name.contains(query, ignoreCase = true) || node.type.contains(query, ignoreCase = true)) {
                    matches[count++] = index
                }
            }
            positions = matches.copyOf(count)
        }
        previous = nodes
        return positions
    }
}
