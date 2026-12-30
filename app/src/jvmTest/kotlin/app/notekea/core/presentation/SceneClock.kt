package app.notekea.core.presentation

import androidx.compose.ui.ImageComposeScene
import org.jetbrains.skia.Image

class SceneClock(private val frames: Int = 4, private val frameNanos: Long = FRAME_NANOS) {
    private var frame = 0L

    fun settle(scene: ImageComposeScene) {
        repeat(frames) { render(scene) }
    }

    fun render(scene: ImageComposeScene): Image = scene.render((frame++) * frameNanos)

    companion object {
        const val MENU_FRAME_NANOS = 160_000_000L
        private const val FRAME_NANOS = 16_000_000L
    }
}
