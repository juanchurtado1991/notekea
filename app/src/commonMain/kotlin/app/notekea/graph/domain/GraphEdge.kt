package app.notekea.graph.domain

import app.notekea.core.notes.domain.RelativePath

/** Two notes joined by a link, or close in meaning when [isRelated]; undirected: [first] sorts before [second]. */
data class GraphEdge(
    val first: RelativePath,
    val second: RelativePath,
    val isRelated: Boolean = false
) {
    /** The end that is not [path]; null when the edge does not reach it. */
    fun other(path: RelativePath): RelativePath? = when (path) {
        first -> second
        second -> first
        else -> null
    }

    companion object {
        fun between(
            one: RelativePath,
            other: RelativePath,
            isRelated: Boolean = false
        ): GraphEdge = if (one.value <= other.value) {
            GraphEdge(one, other, isRelated)
        } else {
            GraphEdge(other, one, isRelated)
        }
    }
}
