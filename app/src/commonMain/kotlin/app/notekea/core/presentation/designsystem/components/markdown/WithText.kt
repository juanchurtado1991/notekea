package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout

/**
 * Content placed with a sibling text's layout, composed in the same frame the text is measured so it never lags a frame
 * behind.
 */
@Composable
internal fun BoxScope.WithText(content: @Composable BoxScope.() -> Unit) {
    SubcomposeLayout(Modifier.matchParentSize()) { constraints ->
        val placeables = subcompose(slotId = Unit) {
            Box(content = content)
        }.map { it.measure(constraints) }

        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEach { it.place(0, 0) }
        }
    }
}
