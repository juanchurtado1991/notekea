package app.notekea.shell.data.chat

import app.notekea.chat.domain.answer.VaultFindings
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.VaultLook
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * The chat's [VaultFindings], made of the suggestions feature: open tasks past their date, links to notes that do not
 * exist and notes almost the same, a line each.
 */
class SuggestionsForChat(
    private val findSuggestions: FindSuggestionsUseCase,
    private val vaultSettingsReader: VaultSettingsReader,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val dispatchers: AppDispatchers
) : VaultFindings {
    /**
     * The lines found today in the [notes] of the vault at [vaultPath], whose [texts] are given, the first
     * [MOST_LINES]; tasks past their date at most half of them, so a link to no note is still told.
     */
    override suspend fun of(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        texts: Map<RelativePath, NoteText>
    ): List<String> {
        val daily = vaultSettingsReader.dailyNotes(vaultPath = vaultPath)

        val look = VaultLook(
            notes = notes,
            texts = texts,
            attachments = emptyList(),
            today = CalendarDate.today(localCalendar = localCalendar, clock = clock),
            daily = daily ?: DailyNoteSettings.DEFAULT,
            templatesFolder = vaultSettingsReader.templates(vaultPath = vaultPath)?.folder
        )

        // Every note parsed, as the suggestions' screen does: off the thread the chat is collected on.
        val found = withContext(context = dispatchers.default) {
            findSuggestions(look = look, kinds = KINDS).mapNotNull { lineOf(suggestion = it) }
        }

        val past = pastOf(look = look).take(n = MOST_LINES / 2)
        return (past + found).take(n = MOST_LINES)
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
