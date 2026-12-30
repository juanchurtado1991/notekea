package app.notekea.core.ui.window

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import app.notekea.core.appearance.domain.WindowBounds
import app.notekea.core.designsystem.platform.BeforeWindowClose
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.viewmodel.koinViewModel
import java.awt.Dimension
import kotlin.math.roundToInt

private const val SAVE_DELAY_MILLIS = 500L

@Composable
fun FrameWindowScope.FollowWindowBounds(state: WindowState, viewModel: WindowBoundsViewModel = koinViewModel()) {
    LaunchedEffect(window) {
        val minimum = WindowSizes.MINIMUM

        window.minimumSize = Dimension(minimum.width.value.roundToInt(), minimum.height.value.roundToInt())
    }

    BeforeWindowClose {
        windowBoundsIntent(state.placement, state.size, state.position)?.let(viewModel::onIntent)
        val done = CompletableDeferred<Unit>()
        viewModel.onIntent(WindowBoundsIntent.OnFlushRequest(done))
        done.await()
    }

    LaunchedEffect(state) {
        snapshotFlow {
            windowBoundsIntent(
                state.placement,
                state.size,
                state.position
            )
        }.collectLatest { intent ->
            delay(SAVE_DELAY_MILLIS)
            intent?.let(viewModel::onIntent)
        }
    }
}

fun windowBoundsIntent(
    placement: WindowPlacement,
    size: DpSize,
    position: WindowPosition
): WindowBoundsIntent? = when (placement) {
    WindowPlacement.Maximized -> {
        WindowBoundsIntent.OnMaximized
    }

    WindowPlacement.Fullscreen -> {
        null
    }

    WindowPlacement.Floating -> {
        WindowBoundsIntent.OnFloating(
            WindowBounds(
                size.width.value.roundToInt(),
                size.height.value.roundToInt(),
                xDp = position.x.value
                    .takeIf { position.isSpecified }
                    ?.roundToInt(),
                yDp = position.y.value
                    .takeIf { position.isSpecified }
                    ?.roundToInt(),
                isMaximized = false
            )
        )
    }
}
