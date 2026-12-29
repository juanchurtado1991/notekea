package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val LABEL_LINES = 2
private const val PREVIEW_WIDTH_DP = 240
private const val PREVIEW_LABEL = "Remember for next time"
private const val PREVIEW_LONG = "How to water tomatoes under glass through a dry summer, week by week"
private const val PREVIEW_SITE = "fao.org"

/**
 * A checkbox with its [label] drawn beside it, [supportingText] under that and [leading], such as an icon, between:
 * all of it ticks, and a screen reader reads it once.
 */
@Composable
fun NotekeaLabeledCheckbox(
    checked: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    leading: (@Composable () -> Unit)? = null
) {
    // The box and what leads stay beside the first line of a label of two.
    val lineHeight = with(LocalDensity.current) { style.lineHeight.toDp() }

    Row(
        modifier.checkable(checked, onClick).padding(vertical = NotekeaDimensions.SpacingXs),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        Box(Modifier.height(lineHeight), Alignment.Center) { CheckboxMark(checked) }
        leading?.let { Box(Modifier.height(lineHeight), Alignment.Center) { it() } }

        Column(Modifier.weight(1f, false)) {
            Text(
                label,
                style = style,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = LABEL_LINES,
                overflow = TextOverflow.Ellipsis
            )

            supportingText?.let { NotekeaMutedText(it, maxLines = 1) }
        }
    }
}

@Preview
@Composable
private fun NotekeaLabeledCheckboxPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            NotekeaLabeledCheckbox(false, {}, PREVIEW_LABEL)
            NotekeaLabeledCheckbox(true, {}, PREVIEW_LONG, supportingText = PREVIEW_SITE)
        }
    }
}
