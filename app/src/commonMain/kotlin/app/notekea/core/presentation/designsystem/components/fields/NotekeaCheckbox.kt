package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_LABEL = "Buy flour"

/**
 * A small square checkbox alone: [label] is for screen readers and is not drawn. With its text beside it, it is a
 * [NotekeaLabeledCheckbox].
 */
@Composable
fun NotekeaCheckbox(
    checked: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    size: Int = CHECKBOX_SIZE_DP
) = CheckboxMark(
    checked,
    modifier.checkable(checked, onClick).semantics { contentDescription = label },
    size
)

@Preview
@Composable
private fun NotekeaCheckboxPreview() {
    NotekeaPreviewThemes {
        Row(
            horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotekeaCheckbox(false, {}, PREVIEW_LABEL)
            NotekeaCheckbox(true, {}, PREVIEW_LABEL)
            NotekeaCheckbox(true, {}, PREVIEW_LABEL, size = 20)
        }
    }
}
