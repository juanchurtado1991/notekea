package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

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
