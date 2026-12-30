package app.notekea.feature.graph.domain

import app.notekea.core.common.files.RelativePath

data class GraphNode(val path: RelativePath, val links: Int) {
    val name: String
        get() = path.nameWithoutExtension

    val folder: String
        get() = path.topFolder.value
}
