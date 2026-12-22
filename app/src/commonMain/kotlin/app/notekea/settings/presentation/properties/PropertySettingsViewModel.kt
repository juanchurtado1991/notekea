package app.notekea.settings.presentation.properties

import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.preferences.domain.CustomNames
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import app.notekea.core.presentation.BaseViewModel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Settings → Properties: which properties new notes start with and at what value, the statuses offered, and the custom
 * properties "Add property" offers, each with a unique name.
 */
class PropertySettingsViewModel(
    private val store: PropertyPreferencesStore
) : BaseViewModel<PropertyPreferences, PropertySettingsIntent, Nothing>(
        PropertyPreferences()
    ) {
    // Changes are saved in turn, so a flush that gets its own knows the ones before it are on the disk.
    private val saves = Mutex()

    init {
        launchLogged(READ_FAILED) {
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

                    it.copy(newNote)
                }
            }

            is PropertySettingsIntent.OnTagsChange -> {
                save { it.copy(tags = tagsOf(intent.text)) }
            }

            is PropertySettingsIntent.OnStatusAdd -> {
                val status = intent.status.trim()

                if (status.isNotEmpty()) {
                    save { preferences ->
                        val isThere = preferences.statuses.any {
                            it.equals(status, true)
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
                    intent.name.trim(),
                    intent.type
                )

                save {
                    if (CustomNames.isFree(made.name, it)) {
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
                saveCustom(intent.name) {
                    it.copy(start = if (it.start == null) "" else null)
                }
            }

            is PropertySettingsIntent.OnCustomStart -> {
                saveCustom(intent.name) { it.copy(start = intent.text.trim()) }
            }

            is PropertySettingsIntent.OnFlushRequest -> {
                launchLogged(SAVE_FAILED) {
                    saves.withLock { intent.done.complete(Unit) }
                }
            }
        }
    }

    private fun tagsOf(text: String): List<String> = text
        .split(SEPARATORS)
        .map { MarkdownSyntax.tagNameOf(it) }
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
        launchLogged(SAVE_FAILED) {
            saves.withLock { store.update(change) }
        }
    }

    private companion object {
        const val READ_FAILED = "The properties' settings could not be read"
        const val SAVE_FAILED = "The properties' settings could not be saved"
        val SEPARATORS = Regex("[,\\s]+")
    }
}
