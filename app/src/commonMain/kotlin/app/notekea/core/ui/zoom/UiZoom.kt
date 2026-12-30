package app.notekea.core.ui.zoom

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.notekea.core.designsystem.platform.BeforeWindowClose
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.zoomInShortcut
import app.notekea.core.platform.domain.zoomOutShortcut
import app.notekea.core.platform.domain.zoomResetShortcut
import app.notekea.core.ui.shortcuts.WindowShortcut
import app.notekea.core.ui.shortcuts.label
import kotlinx.coroutines.CompletableDeferred
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun UiZoom(
    platformConventions: PlatformConventions,
    viewModel: UiZoomViewModel = koinViewModel(),
    content: @Composable () -> Unit
) {
    val scale by viewModel.state.collectAsState()

    BeforeWindowClose {
        val done = CompletableDeferred<Unit>()
        viewModel.onIntent(UiZoomIntent.OnFlushRequest(done))
        done.await()
    }

    ZoomedContent(
        scale,
        platformConventions,
        viewModel::onIntent,
        content
    )
}

@Composable
private fun ZoomedContent(
    scale: Float,
    platformConventions: PlatformConventions,
    onIntent: (UiZoomIntent) -> Unit,
    content: @Composable () -> Unit
) {
    WindowShortcut(platformConventions.zoomInShortcut) {
        onIntent(UiZoomIntent.OnLarger)
    }

    WindowShortcut(platformConventions.zoomOutShortcut) {
        onIntent(UiZoomIntent.OnSmaller)
    }

    WindowShortcut(platformConventions.zoomResetShortcut) {
        onIntent(UiZoomIntent.OnReset)
    }

    val system = LocalDensity.current

    val resetHint = platformConventions.zoomResetShortcut.label(platformConventions.operatingSystem)

    CompositionLocalProvider(
        LocalDensity provides Density(system.density * scale, system.fontScale),
        LocalUiZoom provides UiZoomState(
            scale,
            { onIntent(UiZoomIntent.OnReset) },
            resetHint
        ),
        content = content
    )
}

val LocalUiZoom = staticCompositionLocalOf { UiZoomState() }
