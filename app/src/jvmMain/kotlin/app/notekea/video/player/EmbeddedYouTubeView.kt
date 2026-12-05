package app.notekea.video.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import com.sun.jna.Native
import java.awt.Canvas
import java.awt.Component
import java.awt.Container
import java.awt.Window
import kotlin.math.roundToInt

/**
 * The YouTube video [id] playing inside Notekea's window on Linux and Windows, over the room [modifier] gives: the
 * system's web view embedded as a child of the view that draws the window ([EmbeddedYouTubeSession]) and moved with
 * the room; hidden while the window [isCovered]. [onCannotEmbed] plays it as before, in a window of its own.
 */
@Composable
fun EmbeddedYouTubeView(
    id: String,
    isCovered: Boolean,
    onCannotEmbed: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val embedding = remember { webViewEmbeddingOfThisSystem() } ?: return

    val session = remember(id) {
        EmbeddedYouTubeSession(
            id = id,
            embedding = embedding,
            parent = ::contentViewId,
            onFailed = { onCannotEmbed(id) }
        )
    }

    var bounds by remember { mutableStateOf<Rect?>(value = null) }

    DisposableEffect(session) {
        session.open()
        onDispose { session.close() }
    }

    LaunchedEffect(session, bounds) {
        val shown = bounds ?: return@LaunchedEffect

        session.place(
            shown = PlayerBounds(
                left = shown.left.roundToInt(),
                top = shown.top.roundToInt(),
                width = shown.width.roundToInt(),
                height = shown.height.roundToInt()
            )
        )
    }

    LaunchedEffect(session, isCovered) { session.hide(isHidden = isCovered) }

    Box(modifier = modifier.onGloballyPositioned { bounds = it.boundsInWindow() })
}

// The native view that draws Notekea's window (Skia's canvas), whose top left is the content's: an X window or an
// HWND, from the window in use or else any that shows.
private fun contentViewId(): Long? {
    val windows = Window.getWindows().filter { it.isShowing }
    val window = windows.firstOrNull { it.isActive } ?: windows.firstOrNull() ?: return null
    val canvas = canvasIn(component = window) ?: return null
    return runCatching { Native.getComponentID(canvas) }.getOrNull()
}

private fun canvasIn(component: Component): Canvas? = when (component) {
    is Canvas -> component.takeIf { it.isShowing }
    is Container -> component.components.firstNotNullOfOrNull { canvasIn(component = it) }
    else -> null
}

// The room the player takes, without starting a real one in the preview.
@Preview
@Composable
private fun EmbeddedYouTubeViewPreview() {
    NotekeaPreviewThemes { Box(modifier = Modifier.size(size = PREVIEW_SIZE_DP.dp)) }
}

private const val PREVIEW_SIZE_DP = 240
