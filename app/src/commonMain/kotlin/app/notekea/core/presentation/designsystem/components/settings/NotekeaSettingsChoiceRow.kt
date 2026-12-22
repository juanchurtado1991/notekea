package app.notekea.core.presentation.designsystem.components.settings

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopUpButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes

private const val PREVIEW_WIDTH_DP = 480
private const val PREVIEW_LABEL = "Language"
private const val PREVIEW_CHOICE = "Español"

/** A [NotekeaSettingsRow] with a pop-up button of [choices]; a new [spotlitAt] spotlights the row, null never does. */
@Composable
fun NotekeaSettingsChoiceRow(
    label: String,
    choice: String,
    choices: List<NotekeaMenuItem>,
    modifier: Modifier = Modifier,
    spotlitAt: Int? = null
) {
    NotekeaSpotlight(spotlitAt, modifier) {
        NotekeaSettingsRow(label) {
            NotekeaPopUpButton(choice, choices, label)
        }
    }
}

@Preview
@Composable
private fun NotekeaSettingsChoiceRowPreview() {
    NotekeaPreviewThemes {
        NotekeaSettingsChoiceRow(
            PREVIEW_LABEL,
            PREVIEW_CHOICE,
            listOf(
                NotekeaMenuItem(PREVIEW_CHOICE, {}, isChecked = true)
            ),
            Modifier.width(PREVIEW_WIDTH_DP.dp)
        )
    }
}
