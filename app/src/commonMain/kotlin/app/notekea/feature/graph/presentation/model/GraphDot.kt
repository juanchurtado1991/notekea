package app.notekea.feature.graph.presentation.model

import app.notekea.core.common.files.RelativePath

data class GraphDot(
    val path: RelativePath,
    val name: String,
    val folder: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val depth: Int
)
