package app.notekea.shell.data.chat

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.core.notes.domain.tasks.CrossedTasks
import app.notekea.core.notes.domain.text.NoteText
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.feature.chat.domain.replies.VaultFindings
import app.notekea.feature.suggestions.domain.FindSuggestionsUseCase
import app.notekea.feature.suggestions.domain.Suggestion
import app.notekea.feature.suggestions.domain.VaultLook
import kotlin.time.Clock
import kotlinx.coroutines.withContext

class SuggestionsForChat(
    private val findSuggestions: FindSuggestionsUseCase,
    private val vaultSettingsReader: VaultSettingsReader,
    private val localCalendar: LocalCalendar,
    private val clock: Clock,
    private val dispatchers: AppDispatchers
) : VaultFindings {
    override suspend fun of(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        texts: Map<RelativePath, NoteText>
    ): List<String> {
        val look = VaultLook(
            notes,
            texts,
            emptyList(),
            CalendarDate.today(localCalendar, clock),
            vaultSettingsReader.dailyNotesOrDefault(vaultPath),
            vaultSettingsReader.templates(vaultPath)?.folder
        )

        // Parses every note, so it runs off the thread the chat is collected on.
        val found = withContext(dispatchers.default) {
            findSuggestions(look = look, kinds = KINDS).mapNotNull { lineOf(it) }
        }

        val past = pastOf(look = look).take(MOST_LINES / 2)
        return (past + crossedOf(look) + found).take(MOST_LINES)
    }

    private fun crossedOf(look: VaultLook): List<String> = CrossedTasks.of(look.written).map { crossed ->
        val state = if (crossed.isDone) "checked" else "unchecked"
        val listName = crossed.list.file.path.nameWithoutExtension
        val name = crossed.named.file.path.nameWithoutExtension
        "Task [[$name]] $state in $listName, while $name has ${crossed.property}: ${crossed.isChecked}"
    }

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
