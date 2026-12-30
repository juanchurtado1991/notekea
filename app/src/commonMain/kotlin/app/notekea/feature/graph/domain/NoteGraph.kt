package app.notekea.feature.graph.domain

import app.notekea.core.common.files.RelativePath

data class NoteGraph(val nodes: List<GraphNode>, val edges: List<GraphEdge>) {
    fun depthsFrom(center: RelativePath, depth: Int): Map<RelativePath, Int> {
        val neighbors = neighbors()
        val depths = mutableMapOf(center to 0)
        var ring = setOf(center)

        for (step in 1..depth) {
            ring = ring.flatMapTo(destination = HashSet()) { neighbors[it].orEmpty() } - depths.keys
            ring.forEach { depths[it] = step }
        }

        return depths
    }

    fun only(paths: Set<RelativePath>): NoteGraph = NoteGraph(
        nodes.filter {
            it.path in paths
        },
        edges.filter {
            it.first in paths && it.second in paths
        }
    )

    fun withoutFolders(folders: Set<String>): NoteGraph = if (folders.isEmpty()) {
        this
    } else {
        only(
            nodes
                .filter {
                    it.folder !in folders
                }.mapTo(HashSet()) { it.path }
        )
    }

    fun withoutOrphans(): NoteGraph {
        val joined = edges.flatMapTo(HashSet()) { listOf(it.first, it.second) }

        return only(nodes.mapTo(destination = HashSet()) { it.path } intersect joined)
    }

    fun withRelated(center: RelativePath, related: List<RelativePath>): NoteGraph {
        val known = edges.mapTo(HashSet()) {
            it.first to it.second
        }

        val added = related
            .map { GraphEdge.between(center, it, true) }
            .filter {
                (it.first to it.second) !in known
            }

        return copy(edges = edges + added)
    }

    fun withLink(one: RelativePath, other: RelativePath): NoteGraph = copy(
        shifted(one, other, 1),
        edges + GraphEdge.between(one, other)
    )

    fun withoutLink(one: RelativePath, other: RelativePath): NoteGraph = copy(
        shifted(
            one,
            other,
            -1
        ),
        edges - GraphEdge.between(one, other)
    )

    private fun shifted(
        one: RelativePath,
        other: RelativePath,
        by: Int
    ): List<GraphNode> = nodes.map {
        if (it.path == one || it.path == other) it.copy(links = it.links + by) else it
    }

    fun neighbors(): Map<RelativePath, List<RelativePath>> {
        val neighbors = HashMap<RelativePath, MutableList<RelativePath>>()

        edges.forEach { edge ->
            neighbors.getOrPut(key = edge.first) { mutableListOf() } += edge.second
            neighbors.getOrPut(key = edge.second) { mutableListOf() } += edge.first
        }

        return neighbors
    }
}
