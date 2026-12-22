package app.notekea.graph.presentation.model

import app.notekea.core.notes.domain.RelativePath

/** A note as the graph draws it: [depth] is links from the center. */
data class GraphDot(
    val path: RelativePath,
    val name: String,
    val folder: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val depth: Int
)
