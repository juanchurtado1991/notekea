package app.notekea.core.appearance.domain

/**
 * The size and position are those while not maximized (null when none yet), so a maximized window goes back to its own
 * size.
 */
data class WindowBounds(
    val widthDp: Int,
    val heightDp: Int,
    val isMaximized: Boolean,
    val xDp: Int?,
    val yDp: Int?
)
