package app.notekea.core.notes.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/**
 * The properties every new note starts with, made by hand or by the chat: those chosen in Settings → Properties, by
 * default the day it was `created`, which the file's own dates lose when a vault is copied or synced, and an empty
 * `tags` list, ready to fill (the developer's requests of 2026-11-14 and 2026-12-14). A note that already has
 * properties (a template's, a clipped page's) keeps its.
 */
class NewNoteDefaults(
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val preferences: PropertyPreferencesStore? = null
) {
    private val patch = FrontmatterPatch()

    /** The frontmatter of a note created now; empty when no property is chosen. */
    suspend fun header(): String {
        val today = CalendarDate.today(localCalendar = localCalendar, clock = clock)
        val chosen = preferences?.observe()?.first() ?: PropertyPreferences()

        return KnownProperty.entries
            .filter { it in chosen.newNote }
            .fold(initial = "") { header, property ->
                patch.add(
                    header = header,
                    key = property.key,
                    value = property.startValue(today = today, statuses = chosen.statuses)
                )
            }
    }

    /** [text] as a new note's: with the default properties unless it brings its own. */
    suspend fun on(text: String): String = if (text.startsWith(prefix = FENCE)) text else header() + text

    private companion object {
        const val FENCE = "---"
    }
}
