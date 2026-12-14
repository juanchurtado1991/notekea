package app.notekea.settings.presentation.properties

import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import app.notekea.core.presentation.BaseViewModel

/**
 * Settings → Properties (the developer, 2026-12-14): which properties every new note starts with, and the statuses the
 * status property offers, a new one at the end.
 */
class PropertySettingsViewModel(
    private val store: PropertyPreferencesStore
) : BaseViewModel<PropertyPreferences, PropertySettingsIntent, Nothing>(
    initialState = PropertyPreferences()
) {
    init {
        launchLogged(message = READ_FAILED) {
            store.observe().collect { preferences ->
                reduce { preferences }
            }
        }
    }

    override fun handleIntent(intent: PropertySettingsIntent) {
        when (intent) {
            is PropertySettingsIntent.OnNewNoteToggle -> {
                save {
                    val isOn = intent.property in it.newNote
                    it.copy(newNote = if (isOn) it.newNote - intent.property else it.newNote + intent.property)
                }
            }

            is PropertySettingsIntent.OnStatusAdd -> {
                val status = intent.status.trim()
                if (status.isNotEmpty()) {
                    save { if (status in it.statuses) it else it.copy(statuses = it.statuses + status) }
                }
            }

            is PropertySettingsIntent.OnStatusRemove -> {
                save { it.copy(statuses = it.statuses - intent.status) }
            }
        }
    }

    private fun save(change: (PropertyPreferences) -> PropertyPreferences) {
        launchLogged(message = SAVE_FAILED) { store.update(change = change) }
    }

    private companion object {
        const val READ_FAILED = "The properties' settings could not be read"
        const val SAVE_FAILED = "The properties' settings could not be saved"
    }
}
