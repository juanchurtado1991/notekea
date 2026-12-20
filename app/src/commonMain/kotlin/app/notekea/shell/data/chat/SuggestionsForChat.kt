package app.notekea.shell.data.chat

import app.notekea.chat.domain.replies.VaultFindings
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.VaultLook
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * The chat's [VaultFindings], made of the suggestions feature: open tasks past their date, tasks checked unlike the
 * note they link to, links to notes that do not exist and notes almost the same, a line each.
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
        val look = VaultLook(
            notes = notes,
            texts = texts,
            attachments = emptyList(),
            today = CalendarDate.today(localCalendar = localCalendar, clock = clock),
            daily = vaultSettingsReader.dailyNotesOrDefault(vaultPath = vaultPath),
            templatesFolder = vaultSettingsReader.templates(vaultPath = vaultPath)?.folder
        )

        // Every note parsed, as the suggestions' screen does: off the thread the chat is collected on.
        val found = withContext(context = dispatchers.default) {
            findSuggestions(look = look, kinds = KINDS).mapNotNull { lineOf(suggestion = it) }
        }

        val past = pastOf(look = look).take(n = MOST_LINES / 2)
        return (past + crossedOf(look = look) + found).take(n = MOST_LINES)
    }

    // A task that is only a link to a note, checked unlike that note's one checkbox property: told by the code, as
    // the 12B asked to find such disagreements made one up between two notes that agree (fresh 25, batch 20i).
    private fun crossedOf(look: VaultLook): List<String> {
        val byName = look.written.associateBy { it.file.path.nameWithoutExtension.lowercase() }

        return look.written.flatMap { note ->
            note.metadata.tasks.mapNotNull { task ->
                linkedOf(task = task, byName = byName)?.let {
                    crossedLine(list = note, task = task, linked = it)
                }
            }
        }
    }

    // The note a task names alone, as `[[Deep Work]]`.
    private fun linkedOf(task: NoteTask, byName: Map<String, NoteEntry>): NoteEntry? {
        val match = MarkdownPatterns.WIKI_LINK.matchEntire(input = task.text.trim()) ?: return null
        if (match.groupValues[MarkdownPatterns.EMBED_GROUP].isNotEmpty()) return null

        val name = MarkdownPatterns
            .notesLinkedIn(text = match.value)
            .firstOrNull()
            ?.lowercase() ?: return null

        return byName[name]
    }

    private fun crossedLine(list: NoteEntry, task: NoteTask, linked: NoteEntry): String? {
        val boxes = linked.metadata.properties.filter {
            it.value is PropertyValue.Checkbox
        }

        val box = boxes.singleOrNull() ?: return null
        val isChecked = (box.value as PropertyValue.Checkbox).isChecked
        if (isChecked == task.isDone) return null

        val state = if (task.isDone) "checked" else "unchecked"
        val listName = list.file.path.nameWithoutExtension
        val name = linked.file.path.nameWithoutExtension
        return "Task [[$name]] $state in $listName, while $name has ${box.key}: $isChecked"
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
