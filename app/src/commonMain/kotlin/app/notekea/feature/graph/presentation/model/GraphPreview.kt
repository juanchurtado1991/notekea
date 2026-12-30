package app.notekea.feature.graph.presentation.model

import app.notekea.core.common.files.RelativePath

data class GraphPreview(
    val path: RelativePath,
    val name: String,
    val folder: String,
    val snippet: String,
    val connected: List<RelativePath>,
    val suggested: List<RelativePath>
)
