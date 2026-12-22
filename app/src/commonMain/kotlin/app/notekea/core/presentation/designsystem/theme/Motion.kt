package app.notekea.core.presentation.designsystem.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable

/** A tween of [durationMillis], or no animation where motion is reduced. */
@Composable
fun <T> motionTween(durationMillis: Int): FiniteAnimationSpec<T> = if (LocalReduceMotion.current) {
    snap()
} else {
    tween(durationMillis)
}

/** A spring without bounce for what moves into place, as AppKit's panels move; no animation where motion is reduced. */
@Composable
fun <T> motionSpring(): FiniteAnimationSpec<T> = if (LocalReduceMotion.current) {
    snap()
} else {
    spring(Spring.DampingRatioNoBouncy, SPRING_STIFFNESS)
}

private const val SPRING_STIFFNESS = 500f

/** Brings the row at [index] into view, gliding unless [reduceMotion]; nothing moves for one in view, or none (-1). */
suspend fun LazyListState.followItem(index: Int, reduceMotion: Boolean) {
    val isVisible = layoutInfo.visibleItemsInfo.any {
        it.index == index && it.offset >= 0
    }

    if (index < 0 || isVisible) return
    if (reduceMotion) scrollToItem(index) else animateScrollToItem(index)
}
