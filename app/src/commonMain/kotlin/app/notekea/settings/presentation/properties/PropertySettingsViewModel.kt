package app.notekea.settings.presentation.properties

import app.notekea.core.preferences.domain.CustomNames
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import app.notekea.core.presentation.BaseViewModel

/**
 * Settings → Properties (the developer, 2026-12-14): which properties every new note starts with and at what
 * value, the statuses the status property offers, a new one at the end, and the custom properties "Add property"
 * offers, each with a name no known or custom property has.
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

                    val newNote = if (isOn) {
                        it.newNote - intent.property
                    } else {
                        it.newNote + intent.property
                    }

                    it.copy(newNote = newNote)
                }
            }

            is PropertySettingsIntent.OnTagsChange -> {
                save { it.copy(tags = tagsOf(text = intent.text)) }
            }

            is PropertySettingsIntent.OnStatusAdd -> {
                val status = intent.status.trim()

                if (status.isNotEmpty()) {
                    save { preferences ->
                        val isThere = preferences.statuses.any {
                            it.equals(other = status, ignoreCase = true)
                        }

                        if (isThere) {
                            preferences
                        } else {
                            preferences.copy(statuses = preferences.statuses + status)
                        }
                    }
                }
            }

            is PropertySettingsIntent.OnStatusRemove -> {
                save { it.copy(statuses = it.statuses - intent.status) }
            }

            is PropertySettingsIntent.OnStatusDefault -> {
                save { it.copy(defaultStatus = intent.status) }
            }

            is PropertySettingsIntent.OnCustomAdd -> {
                val made = CustomProperty(
                    name = intent.name.trim(),
                    type = intent.type
                )

                save {
                    if (CustomNames.isFree(made.name, preferences = it)) {
                        it.copy(custom = it.custom + made)
                    } else {
                        it
                    }
                }
            }

            is PropertySettingsIntent.OnCustomRemove -> {
                save { chosen ->
                    chosen.copy(custom = chosen.custom.filterNot { it.name == intent.name })
                }
            }

            is PropertySettingsIntent.OnCustomToggle -> {
                saveCustom(name = intent.name) {
                    it.copy(start = if (it.start == null) "" else null)
                }
            }

            is PropertySettingsIntent.OnCustomStart -> {
                saveCustom(name = intent.name) { it.copy(start = intent.text.trim()) }
            }
        }
    }

    private fun tagsOf(text: String): List<String> = text
        .split(SEPARATORS)
        .map { it.removePrefix(prefix = TAG_MARK) }
        .filter { it.isNotBlank() }
        .distinct()

    private fun saveCustom(name: String, change: (CustomProperty) -> CustomProperty) {
        save { chosen ->
            chosen.copy(
                custom = chosen.custom.map {
                    if (it.name == name) {
                        change(it)
                    } else {
                        it
                    }
                }
            )
        }
    }

    private fun save(change: (PropertyPreferences) -> PropertyPreferences) {
        launchLogged(message = SAVE_FAILED) { store.update(change = change) }
    }

    private companion object {
        const val READ_FAILED = "The properties' settings could not be read"
        const val SAVE_FAILED = "The properties' settings could not be saved"
        const val TAG_MARK = "#"
        val SEPARATORS = Regex(pattern = "[,\\s]+")
    }
}
