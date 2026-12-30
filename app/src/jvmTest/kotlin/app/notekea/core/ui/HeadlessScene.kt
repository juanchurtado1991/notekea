package app.notekea.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.util.concurrent.ConcurrentLinkedQueue
import javax.swing.SwingUtilities
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable

/**
 * A scene whose effects all run in [UiThread]. By itself Compose lets one that waited, as the wheel's scrolling does,
 * go on in the timer's thread while the test draws in this one.
 */
fun headlessScene(
    width: Int,
    height: Int,
    density: Density = Density(1f),
    content: @Composable () -> Unit
): ImageComposeScene {
    val dispatcher = FrameDispatcher()

    return ImageComposeScene(width, height, density, coroutineContext = dispatcher) {
        LaunchedEffect(dispatcher) {
            try {
                while (true) withFrameNanos { dispatcher.runWaiting() }
            } finally {
                dispatcher.close()
            }
        }

        content()
    }
}

/** Not Swing's: a test holds [UiThread] while it draws, so what it would post there never runs. */
private class FrameDispatcher : CoroutineDispatcher() {
    private val waiting = ConcurrentLinkedQueue<Runnable>()

    @Volatile
    private var isClosed = false

    override fun isDispatchNeeded(context: CoroutineContext): Boolean = !SwingUtilities.isEventDispatchThread()

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        waiting += block
        if (isClosed) SwingUtilities.invokeLater(::runWaiting)
    }

    // With no more frames, an effect a timer resumed would never end, nor free what it holds: a tooltip's lock is one
    // for the whole process, and no later test would show one.
    fun close() {
        isClosed = true
        runWaiting()
    }

    fun runWaiting() {
        while (true) (waiting.poll() ?: return).run()
    }
}
