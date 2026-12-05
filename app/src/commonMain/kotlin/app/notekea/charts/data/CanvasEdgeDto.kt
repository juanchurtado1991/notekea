package app.notekea.charts.data

import com.ghost.serialization.annotations.GhostSerialization

/** An edge from one node to another, an arrow at its end. */
@GhostSerialization
data class CanvasEdgeDto(
    val id: String,
    val fromNode: String,
    val toNode: String,
    val fromSide: String? = null,
    val toSide: String? = null,
    val toEnd: String? = null,
    val fromEnd: String? = null,
    val color: String? = null,
    val label: String? = null
)
