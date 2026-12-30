package app.notekea.core.appearance.domain

data class WindowBounds(
    val widthDp: Int,
    val heightDp: Int,
    val isMaximized: Boolean,
    val xDp: Int?,
    val yDp: Int?
)
