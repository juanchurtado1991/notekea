package app.notekea.feature.settings.presentation.help

import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.ui.settings.SettingsSpotlight
import app.notekea.feature.settings.domain.SettingsHelpError
import app.notekea.feature.settings.domain.SettingsHelpExchange

data class SettingsHelpState(
    val exchanges: List<SettingsHelpExchange> = emptyList(),
    val draft: String = "",
    val isAnswering: Boolean = false,
    val error: SettingsHelpError? = null,
    val spotlight: SettingsSpotlight? = null,
    val model: ModelReadiness = ModelReadiness.CHECKING
) {
    val canAsk: Boolean get() =
        model.canAsk &&
            draft.isNotBlank() &&
            !isAnswering
}
