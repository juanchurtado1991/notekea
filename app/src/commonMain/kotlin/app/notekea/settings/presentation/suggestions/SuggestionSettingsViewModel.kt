package app.notekea.settings.presentation.suggestions

import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.suggestions.domain.SuggestionPreferences
import app.notekea.core.suggestions.domain.SuggestionPreferencesStore

/**
 * Settings → Suggestions (`docs/suggestions.md`, "Where it lives"): each kind of suggestion on or off, the tips shown
 * or hidden, and Show the tips again, which forgets the tips learnt.
 */
class SuggestionSettingsViewModel(
    private val store: SuggestionPreferencesStore
) : BaseViewModel<SuggestionPreferences, SuggestionSettingsIntent, Nothing>(
    initialState = SuggestionPreferences()
) {
    init {
        launchLogged(message = READ_FAILED) {
            store.observe().collect { preferences ->
                reduce { preferences }
            }
        }
    }

    override fun handleIntent(intent: SuggestionSettingsIntent) {
        when (intent) {
            is SuggestionSettingsIntent.OnKindToggle -> {
                save {
                    val isOn = intent.kind in it.kinds
                    it.copy(kinds = if (isOn) it.kinds - intent.kind else it.kinds + intent.kind)
                }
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
        launchLogged(message = SAVE_FAILED) { store.save(preferences = change(state.value)) }
    }

    private companion object {
        const val READ_FAILED = "The suggestions' settings could not be read"
        const val SAVE_FAILED = "The suggestions' settings could not be saved"
    }
}
