package app.notekea.core.presentation.designsystem.components.feedback

import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable

private const val TOOLTIP_SEPARATOR = "  "

/** [content] with a tooltip of [label] and [shortcutHint] on hover, below it or beside it when [isBeside]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotekeaTooltip(
    label: String,
    shortcutHint: String? = null,
    isBeside: Boolean = false,
    content: @Composable () -> Unit
) {
    TooltipBox(
        TooltipDefaults.rememberTooltipPositionProvider(
            if (isBeside) TooltipAnchorPosition.End else TooltipAnchorPosition.Below
        ),
        {
            // Its text is in another layer of the window: left selectable inside selectable text, a press there
            // crashes while the selection sorts texts of two layers.
            DisableSelection {
                PlainTooltip {
                    Text(listOfNotNull(label, shortcutHint).joinToString(TOOLTIP_SEPARATOR))
                }
            }
        },
        rememberTooltipState(),
        hasAction = false,
        content = content
    )
}
