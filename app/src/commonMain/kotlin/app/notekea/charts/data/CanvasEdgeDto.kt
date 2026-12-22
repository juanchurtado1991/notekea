package app.notekea.charts.data

import com.ghost.serialization.annotations.GhostSerialization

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
