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

        settings.putString(
            key = DEFAULT_STATUS_KEY,
            value = preferences.defaultStatus.orEmpty()
        )

        settings.putBoolean(key = TAGS_SWITCH_KEY, value = true)

        settings.putString(
            key = CUSTOM_KEY,
            value = preferences.custom.joinToString(separator = LINE) {
                it.type.name + TYPE_END + it.name
            }
        )

        settings.putString(
            key = CUSTOM_START_KEY,
            value = preferences.customChosen.joinToString(separator = LINE) {
                it.name + VALUE_START + it.start
            }
        )
    }

    // Never written yet, each keeps its default; written empty, it stays empty (no status, no property).
    private fun read(): PropertyPreferences {
        val tags = linesOf(key = TAGS_KEY).orEmpty()

        val newNote = linesOf(key = NEW_NOTE_KEY)?.let { names ->
            KnownProperty
                .entries
                .filter {
                    it.name in names
                }
                .toSet()
        } ?: PropertyPreferences.DEFAULT_NEW_NOTE

        // Before tags had a switch, typed default tags were on.
        val hadNoSwitch = !settings.getBoolean(key = TAGS_SWITCH_KEY, defaultValue = false)

        val withTags = if (hadNoSwitch && tags.isNotEmpty()) {
            newNote + KnownProperty.TAGS
        } else {
            newNote
        }

        val starts = linesOf(key = CUSTOM_START_KEY).orEmpty().associate {
            it.substringBefore(delimiter = VALUE_START) to it.substringAfter(
                delimiter = VALUE_START,
                missingDelimiterValue = ""
            )
        }

        return PropertyPreferences(
            newNote = withTags,
            tags = tags,
            statuses = linesOf(key = STATUSES_KEY) ?: PropertyPreferences.DEFAULT_STATUSES,
            custom = linesOf(key = CUSTOM_KEY)
                .orEmpty()
                .mapNotNull(::customOf)
                .map { it.copy(start = starts[it.name]) },
            defaultStatus = settings.getStringOrNull(key = DEFAULT_STATUS_KEY)?.takeIf {
                it.isNotBlank()
            }
        )
    }

    // `TYPE name`, the type first: a name may hold spaces. A line whose type is unknown is skipped.
    private fun customOf(line: String): CustomProperty? {
        val type = PropertyType.entries.firstOrNull {
            line.startsWith(prefix = it.name + TYPE_END)
        } ?: return null

        val name = line.substringAfter(delimiter = TYPE_END).trim()
        return CustomProperty(name = name, type = type).takeIf { name.isNotEmpty() }
    }

    private fun linesOf(key: String): List<String>? = settings
        .getStringOrNull(key = key)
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
