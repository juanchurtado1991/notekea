package app.notekea.core.presentation.designsystem.components.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopUpButton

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
