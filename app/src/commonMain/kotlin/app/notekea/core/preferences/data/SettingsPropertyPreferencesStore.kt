package app.notekea.core.preferences.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.Flow

/** [PropertyPreferencesStore] on Multiplatform Settings, `properties.*` keys; lists written one a line. */
class SettingsPropertyPreferencesStore(
    private val settings: Settings,
    dispatchers: AppDispatchers
) : PropertyPreferencesStore {
    private val held = HeldSetting(dispatchers = dispatchers, read = ::read, write = ::write)

    override fun observe(): Flow<PropertyPreferences> = held.observe()

    override suspend fun update(change: (PropertyPreferences) -> PropertyPreferences) =
        held.update(change = change)

    private fun write(preferences: PropertyPreferences) {
        settings.putString(
            key = NEW_NOTE_KEY,
            value = preferences.newNote.joinToString(separator = LINE) { it.name }
        )

        settings.putString(
            key = TAGS_KEY,
            value = preferences.tags.joinToString(separator = LINE)
        )

        settings.putString(
            key = STATUSES_KEY,
            value = preferences.statuses.joinToString(separator = LINE)
        )
    }

    // Never written yet, each keeps its default; written empty, it stays empty (no status, no property).
    private fun read(): PropertyPreferences {
        val newNote = linesOf(key = NEW_NOTE_KEY)?.let { names ->
            PropertyPreferences.SWITCHED.filter { it.name in names }.toSet()
        }

        return PropertyPreferences(
            newNote = newNote ?: PropertyPreferences.DEFAULT_NEW_NOTE,
            tags = linesOf(key = TAGS_KEY).orEmpty(),
            statuses = linesOf(key = STATUSES_KEY) ?: PropertyPreferences.DEFAULT_STATUSES
        )
    }

    private fun linesOf(key: String): List<String>? = settings
        .getStringOrNull(key = key)
        ?.split(LINE)
        ?.filter { it.isNotBlank() }

    private companion object {
        const val NEW_NOTE_KEY = "properties.new_note"
        const val STATUSES_KEY = "properties.statuses"
        const val TAGS_KEY = "properties.tags"
        const val LINE = "\n"
    }
}
