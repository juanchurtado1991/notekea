package app.notekea.core.presentation

import androidx.compose.ui.ImageComposeScene
import org.jetbrains.skia.Image

/**
 * The time of a scene test: each [settle] renders [frames] more frames, [frameNanos] apart, so what a click or a key
 * started (effects, recompositions, short animations) is on the image the test then reads.
 */
class SceneClock(
    private val frames: Int = 4,
    private val frameNanos: Long = FRAME_NANOS
) {
    private var frame = 0L

    fun settle(scene: ImageComposeScene) {
        repeat(frames) { render(scene) }
    }

    /** Renders the next frame alone. */
    fun render(scene: ImageComposeScene): Image = scene.render((frame++) * frameNanos)

    companion object {
        /** Far enough apart for menus to open and close, which animate. */
        const val MENU_FRAME_NANOS = 160_000_000L
        private const val FRAME_NANOS = 16_000_000L
    }
}
