package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes

/**
 * What is drawn over or behind a text of the same box, placed with the text's layout ([content]): it is composed once
 * the text is measured, in the same frame, or a checkbox or a background would come one frame after its text.
 */
@Composable
internal fun BoxScope.WithText(content: @Composable BoxScope.() -> Unit) {
    SubcomposeLayout(modifier = Modifier.matchParentSize()) { constraints ->
        val placeables = subcompose(slotId = Unit) {
            Box(content = content)
        }.map { it.measure(constraints = constraints) }

        layout(width = constraints.maxWidth, height = constraints.maxHeight) {
            placeables.forEach { it.place(x = 0, y = 0) }
        }
    }
}

@Preview
@Composable
private fun WithTextPreview() {
    NotekeaPreviewThemes {
        Box {
            Text(text = "A text")
            WithText { Text(text = "_") }
        }
    }
}
