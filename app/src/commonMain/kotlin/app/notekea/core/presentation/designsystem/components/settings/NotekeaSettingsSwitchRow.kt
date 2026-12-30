package app.notekea.core.presentation.designsystem.components.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSpotlight
import app.notekea.core.presentation.designsystem.components.fields.NotekeaSwitch

/** A [NotekeaSettingsRow] with a switch; a new [spotlitAt] spotlights the row, null never does. */
@Composable
fun NotekeaSettingsSwitchRow(
    label: String,
    isOn: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    spotlitAt: Int? = null
) {
    NotekeaSpotlight(spotlitAt, modifier) {
        NotekeaSettingsRow(label, detail = detail) {
            NotekeaSwitch(
                isOn,
                { onToggle() },
                label
            )
        }
    }
}
