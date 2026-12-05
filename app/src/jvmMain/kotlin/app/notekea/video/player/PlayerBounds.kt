package app.notekea.video.player

/** Where an embedded player sits in the native view that holds Notekea's content, in its pixels from the top left. */
internal data class PlayerBounds(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
) {
    /** Whether it has room to show at all: a tab being laid out can be zero by zero for a frame. */
    val hasRoom: Boolean get() = width > 0 && height > 0
}
