package app.notekea.core.preferences.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.Flow

/**
 * [PropertyPreferencesStore] on Multiplatform Settings, `properties.*` keys; lists written one a line, a custom
 * property's start value as `name<tab>value`.
 */
class SettingsPropertyPreferencesStore(
    private val settings: Settings,
    dispatchers: AppDispatchers
) : PropertyPreferencesStore {
    private val held = HeldSetting(dispatchers, ::read, ::write)

    override fun observe(): Flow<PropertyPreferences> = held.observe()

    override suspend fun update(change: (PropertyPreferences) -> PropertyPreferences) = held.update(change)

    private fun write(preferences: PropertyPreferences) {
        settings.putString(
            NEW_NOTE_KEY,
            preferences.newNote.joinToString(LINE) { it.name }
        )

        settings.putString(
            TAGS_KEY,
            preferences.tags.joinToString(LINE)
        )

        settings.putString(
            STATUSES_KEY,
            preferences.statuses.joinToString(LINE)
        )

        settings.putString(
            DEFAULT_STATUS_KEY,
            preferences.defaultStatus.orEmpty()
        )

        settings.putBoolean(TAGS_SWITCH_KEY, true)

        settings.putString(
            CUSTOM_KEY,
            preferences.custom.joinToString(LINE) {
                it.type.name + TYPE_END + it.name
            }
        )

        settings.putString(
            CUSTOM_START_KEY,
            preferences.customChosen.joinToString(LINE) {
                it.name + VALUE_START + it.start
            }
        )
    }

    // Never written yet, each keeps its default; written empty, it stays empty (no status, no property).
    private fun read(): PropertyPreferences {
        val tags = linesOf(TAGS_KEY).orEmpty()

        val newNote = linesOf(NEW_NOTE_KEY)?.let { names ->
            KnownProperty
                .entries
                .filter {
                    it.name in names
                }.toSet()
        } ?: PropertyPreferences.DEFAULT_NEW_NOTE

        // Before tags had a switch, typed default tags were on.
        val hadNoSwitch = !settings.getBoolean(TAGS_SWITCH_KEY, false)

        val withTags = if (hadNoSwitch && tags.isNotEmpty()) {
            newNote + KnownProperty.TAGS
        } else {
            newNote
        }

        val starts = linesOf(key = CUSTOM_START_KEY).orEmpty().associate {
            it.substringBefore(delimiter = VALUE_START) to it.substringAfter(
                VALUE_START,
                ""
            )
        }

        return PropertyPreferences(
            withTags,
            tags,
            linesOf(STATUSES_KEY) ?: PropertyPreferences.DEFAULT_STATUSES,
            linesOf(key = CUSTOM_KEY)
                .orEmpty()
                .mapNotNull(::customOf)
                .map { it.copy(start = starts[it.name]) },
            settings.getStringOrNull(DEFAULT_STATUS_KEY)?.takeIf {
                it.isNotBlank()
            }
        )
    }

    // `TYPE name`, the type first: a name may hold spaces. A line whose type is unknown is skipped.
    private fun customOf(line: String): CustomProperty? {
        val type = PropertyType.entries.firstOrNull {
            line.startsWith(it.name + TYPE_END)
        } ?: return null

        val name = line.substringAfter(TYPE_END).trim()
        return CustomProperty(name = name, type = type).takeIf { name.isNotEmpty() }
    }

    private fun linesOf(key: String): List<String>? = settings
        .getStringOrNull(key)
        ?.split(LINE)
        ?.filter { it.isNotBlank() }

    private companion object {
        const val NEW_NOTE_KEY = "properties.new_note"
        const val STATUSES_KEY = "properties.statuses"
        const val TAGS_KEY = "properties.tags"
        const val CUSTOM_KEY = "properties.custom"
        const val DEFAULT_STATUS_KEY = "properties.default_status"
        const val CUSTOM_START_KEY = "properties.custom_start"
        const val TAGS_SWITCH_KEY = "properties.tags_switch"
        const val VALUE_START = "\t"
        const val TYPE_END = " "
        const val LINE = "\n"
    }
}
