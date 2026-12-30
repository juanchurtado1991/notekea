package app.notekea.core.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.use
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

class HeadlessSceneTest {
    @Test
    fun `what waited goes on in the scene's own thread, never beside its drawing`() {
        val onUiThread = mutableListOf<Boolean>()

        UiThread.run {
            headlessScene(SIZE, SIZE) {
                LaunchedEffect(Unit) {
                    withTimeoutOrNull(WAIT_MILLIS) { awaitCancellation() }
                    onUiThread += SwingUtilities.isEventDispatchThread()
                    delay(WAIT_MILLIS)
                    onUiThread += SwingUtilities.isEventDispatchThread()
                }
            }.use { scene ->
                repeat(FRAMES) {
                    scene.render(it * FRAME_NANOS)
                    Thread.sleep(WAIT_MILLIS)
                }
            }
        }

        assertEquals(listOf(true, true), onUiThread)
    }

    private companion object {
        const val FRAMES = 20
        const val FRAME_NANOS = 16_000_000L
        const val SIZE = 10
        const val WAIT_MILLIS = 10L
    }
}
