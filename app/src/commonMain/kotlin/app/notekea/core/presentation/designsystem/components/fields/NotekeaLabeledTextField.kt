package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_ERROR = "Choose a name without characters like / or :"
private const val PREVIEW_LABEL = "Name"
private const val PREVIEW_VALUE = "Arepas"
private const val PREVIEW_WIDTH_DP = 360

/** The small label above a form's field. */
@Composable
fun NotekeaFieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * A [NotekeaTextField] as wide as its form, with its [label] above it, which also names it for screen readers;
 * [modifier] is the field's.
 */
@Composable
fun NotekeaLabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorText: String? = null,
    isSecret: Boolean = false,
    isCode: Boolean = false,
    onSubmit: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        NotekeaFieldLabel(label)

        NotekeaTextField(
            value,
            onValueChange,
            modifier
                .fillMaxWidth()
                .semantics { contentDescription = label },
            placeholder,
            !isCode,
            errorText,
            isSecret,
            isCode,
            onSubmit
        )
    }
}

@Preview
@Composable
private fun NotekeaFieldLabelPreview() {
    NotekeaPreviewThemes { NotekeaFieldLabel(PREVIEW_LABEL) }
}

@Preview
@Composable
private fun NotekeaLabeledTextFieldPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            NotekeaLabeledTextField(PREVIEW_LABEL, PREVIEW_VALUE, {})

            NotekeaLabeledTextField(PREVIEW_LABEL, PREVIEW_VALUE, {}, errorText = PREVIEW_ERROR)
        }
    }
}
