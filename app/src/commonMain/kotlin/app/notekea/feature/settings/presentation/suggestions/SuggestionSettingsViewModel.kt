package app.notekea.feature.settings.presentation.suggestions

import app.notekea.core.common.toggled
import app.notekea.core.suggestions.domain.SuggestionPreferences
import app.notekea.core.suggestions.domain.SuggestionPreferencesStore
import app.notekea.core.ui.mvi.BaseViewModel

class SuggestionSettingsViewModel(
    private val store: SuggestionPreferencesStore
) : BaseViewModel<SuggestionPreferences, SuggestionSettingsIntent, Nothing>(SuggestionPreferences()) {
    init {
        launchLogged(READ_FAILED) {
            store.observe().collect { preferences ->
                reduce { preferences }
            }
        }
    }

    override fun handleIntent(intent: SuggestionSettingsIntent) {
        when (intent) {
            is SuggestionSettingsIntent.OnKindToggle -> {
                save { it.copy(it.kinds.toggled(intent.kind)) }
            }

            is SuggestionSettingsIntent.OnTipsToggle -> {
                save { it.copy(showsTips = !it.showsTips) }
            }

            is SuggestionSettingsIntent.OnTipsAgain -> {
                save { it.copy(learnt = emptySet(), tip = null, tipSince = null) }
            }
        }
    }

    private fun save(change: (SuggestionPreferences) -> SuggestionPreferences) {
        launchLogged(SAVE_FAILED) { store.update(change) }
    }

    private companion object {
        const val READ_FAILED = "The suggestions' settings could not be read"
        const val SAVE_FAILED = "The suggestions' settings could not be saved"
    }
}
