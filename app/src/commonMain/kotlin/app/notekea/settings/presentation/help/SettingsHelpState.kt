package app.notekea.settings.presentation.help

import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.presentation.settings.SettingsSpotlight
import app.notekea.settings.domain.SettingsHelpError
import app.notekea.settings.domain.SettingsHelpExchange

/**
 * Ask about Settings: the [exchanges] (the last one written while [isAnswering]), the typed [draft], why the last got
 * no reply ([error]), the setting to show ([spotlight]) and whether the [model] can answer; when it cannot, no question
 * is written.
 */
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
