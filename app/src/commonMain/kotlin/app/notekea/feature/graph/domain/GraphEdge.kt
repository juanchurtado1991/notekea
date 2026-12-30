package app.notekea.feature.graph.domain

import app.notekea.core.common.files.RelativePath

data class GraphEdge(
    val first: RelativePath,
    val second: RelativePath,
    val isRelated: Boolean = false
) {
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
