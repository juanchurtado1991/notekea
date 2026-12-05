package app.notekea.charts.data

import com.ghost.serialization.annotations.GhostSerialization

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
    val shape: String? = null,
    val subpath: String? = null,
    val background: String? = null,
    val backgroundStyle: String? = null
)
