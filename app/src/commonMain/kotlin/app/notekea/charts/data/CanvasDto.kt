package app.notekea.charts.data

import com.ghost.serialization.annotations.GhostSerialization

/** A JSON Canvas file as written (jsoncanvas.org, 1.0): its nodes and edges. */
@GhostSerialization
data class CanvasDto(
    val nodes: List<CanvasNodeDto> = emptyList(),
    val edges: List<CanvasEdgeDto> = emptyList()
)

/** A node: text, file, link or group; `shape` is Notekea's own, which Obsidian leaves alone. */
@GhostSerialization
data class CanvasNodeDto(
    val id: String,
    val type: String = "text",
    val x: Int = 0,
    val y: Int = 0,
    val width: Int = 0,
    val height: Int = 0,
    val text: String? = null,
    val file: String? = null,
    val url: String? = null,
    val label: String? = null,
    val color: String? = null,
    val shape: String? = null
)

/** An edge from one node to another, an arrow at its end. */
@GhostSerialization
data class CanvasEdgeDto(
    val id: String,
    val fromNode: String,
    val toNode: String,
    val fromSide: String? = null,
    val toSide: String? = null,
    val toEnd: String? = null,
    val label: String? = null
)
