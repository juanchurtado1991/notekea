package app.notekea.charts.data

import com.ghost.serialization.annotations.GhostSerialization

/** A JSON Canvas file as written (jsoncanvas.org, 1.0): its nodes and edges. */
@GhostSerialization
data class CanvasDto(
    val nodes: List<CanvasNodeDto> = emptyList(),
    val edges: List<CanvasEdgeDto> = emptyList()
)
