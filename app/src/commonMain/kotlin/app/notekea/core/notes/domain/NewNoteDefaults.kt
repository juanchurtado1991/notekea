package app.notekea.core.notes.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/**
 * The properties every new note starts with, made by hand or by the chat: those chosen in Settings → Properties (by
 * default the day it was `created`, which the file's dates lose when a vault is copied or synced; `tags` only when
 * default tags are set), then the custom properties turned on. A note that already has properties keeps its.
 */
class NewNoteDefaults(
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val preferences: PropertyPreferencesStore? = null
) {
    private val patch = FrontmatterPatch()

    /** The frontmatter of a note created now; empty when no property is chosen. */
    suspend fun header(): String {
        val today = CalendarDate.today(localCalendar, clock)
        val kept = preferences?.observe()?.first() ?: PropertyPreferences()

        val known = kept.chosen.fold("") { header, property ->
            patch.add(
                header,
                property.key,
                property.startValue(
                    today,
                    kept.startStatus,
                    kept.tags
                )
            )
        }

        return kept.customChosen.fold(known) { header, property ->
            patch.add(
                header,
                property.name,
                property.startValue(today)
            )
        }
    }

    /** [text] as a new note's: with the default properties unless it brings its own. */
    suspend fun on(
        text: String
    ): String = if (FrontmatterBlocks.closingLineOf(lines = text.lines()) != null) {
        text
    } else {
        header() + text
    }
}
