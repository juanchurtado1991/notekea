package app.notekea.chat.domain.answer

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.VaultLook
import kotlin.time.Clock

/**
 * What the code alone finds to mend in the vault, for a summary asked how the vault could be better: open tasks past
 * their date, links to notes that do not exist and notes almost the same, a line each. The 12B asked for suggestions
 * gave a note with text as empty and a budget line as wrong (fresh 25, 2026-12-13): what it is given is true.
 */
class VaultFindings(
    private val findSuggestions: FindSuggestionsUseCase,
    private val noteTextCache: NoteTextCache,
    private val vaultSettingsReader: VaultSettingsReader,
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) {
    /** The lines found today in the [notes] of the vault at [vaultPath], the first [MOST_LINES]. */
    suspend fun of(vaultPath: String, notes: Collection<NoteEntry>): List<String> {
        val daily = vaultSettingsReader.dailyNotes(vaultPath = vaultPath)

        val look = VaultLook(
            notes = notes,
            texts = noteTextCache.textsOf(vaultPath = vaultPath, notes = notes),
            attachments = emptyList(),
            today = CalendarDate.today(localCalendar = localCalendar, clock = clock),
            daily = daily ?: DailyNoteSettings.DEFAULT,
            templatesFolder = vaultSettingsReader.templates(vaultPath = vaultPath)?.folder
        )

        val found = findSuggestions(
            look = look,
            kinds = KINDS
        ).mapNotNull { lineOf(suggestion = it) }

        return (pastOf(look = look) + found).take(n = MOST_LINES)
    }

    // The open tasks whose date has passed, the oldest first.
    private fun pastOf(look: VaultLook): List<String> {
        val past = look.written.flatMap { note ->
            val open = note.metadata.tasks.filterNot { it.isDone }

            open.mapNotNull { task ->
                val date = task.date?.takeIf { it < look.today } ?: return@mapNotNull null
                val name = note.file.path.nameWithoutExtension
                date to "Open task past its date ${date.iso} in $name: ${task.text.trim()}"
            }
        }

        return past.sortedBy { it.first }.map { it.second }
    }

    private fun lineOf(suggestion: Suggestion): String? = when (suggestion) {
        is Suggestion.BrokenLink -> {
            val name = suggestion.path.nameWithoutExtension
            "Link to a note that does not exist in $name: [[${suggestion.target}]]"
        }

        is Suggestion.Duplicate -> {
            val name = suggestion.path.nameWithoutExtension
            "Notes almost the same: $name and ${suggestion.copy.nameWithoutExtension}"
        }

        else -> {
            null
        }
    }

    private companion object {
        const val MOST_LINES = 12
        val KINDS = setOf(SuggestionKind.BROKEN_LINKS, SuggestionKind.DUPLICATES)
    }
}
