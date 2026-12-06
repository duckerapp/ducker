package com.github.kr328.clash.ui.proxy

/** One query's matching positions in the group's displayed order. */
internal class NodeSearch(private val query: String) {
    private var previous: List<NodeState> = emptyList()
    private var positions = IntArray(0)
    private var result: List<NodeState> = emptyList()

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

    fun matchingNodes(nodes: List<NodeState>): List<NodeState> {
        val matches = matchingPositions(nodes)
        if (result.size != matches.size || matches.indices.any { result[it] !== nodes[matches[it]] }) {
            result = List(matches.size) { nodes[matches[it]] }
        }
        return result
    }
}

/** An independent match cache for each group, including those with no matches yet. */
internal class ProxySearch(query: String) {
    private val needle = query.trim()
    private val matches = mutableMapOf<String, GroupMatch>()
    private var result: List<ProxyGroupState> = emptyList()

    fun matchingGroups(groups: List<ProxyGroupState>): List<ProxyGroupState> {
        if (needle.isEmpty()) return groups

        matches.keys.retainAll(groups.mapTo(HashSet(groups.size)) { it.name })
        val filtered = groups.mapNotNull { group ->
            matches.getOrPut(group.name) { GroupMatch(needle) }.update(group)
        }
        if (result.size != filtered.size || result.indices.any { result[it] !== filtered[it] }) {
            result = filtered
        }
        return result
    }

    private class GroupMatch(query: String) {
        private val search = NodeSearch(query)
        private var source: ProxyGroupState? = null
        private var result: ProxyGroupState? = null

        fun update(group: ProxyGroupState): ProxyGroupState? {
            if (source === group) return result

            val nodes = search.matchingNodes(group.proxies)
            val previous = result
            result = when {
                nodes.isEmpty() -> null
                // Lists by identity, every other field structurally, so a new field cannot go stale.
                previous != null && previous.proxies === nodes && previous == group.copy(proxies = nodes) -> previous
                else -> group.copy(proxies = nodes)
            }
            source = group
            return result
        }
    }
}
