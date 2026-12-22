package app.notekea.suggestions.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.core.notes.domain.templates.DailyNoteSettings

/** A vault for the suggestions' tests: its notes from their texts, on a Saturday, 2026-12-05. */
object SuggestionFixtures {
    val TODAY = CalendarDate(2026, 12, 5)

    /** Notes from their [texts], by path, each with the tasks its text has. */
    fun lookOf(
        texts: Map<String, String>,
        attachments: List<String> = emptyList()
    ): VaultLook = VaultLook(
        texts.map { (path, text) -> entryOf(path, text) },
        texts
            .mapKeys { RelativePath(it.key) }
            .mapValues {
                NoteText(
                    it.value,
                    it.value.lowercase()
                )
            },
        attachments.map { RelativePath(it) },
        TODAY,
        DailyNoteSettings.DEFAULT,
        "templates"
    )

    private fun entryOf(path: String, text: String): NoteEntry {
        val tasks = TaskFinder().tasks(text = text).map { marker ->
            val end = text.indexOf(char = '\n', startIndex = marker.stateIndex).takeIf {
                it >= 0
            } ?: text.length

            NoteTask(
                marker.stateIndex,
                end,
                text.substring(
                    marker.stateIndex + TASK_TEXT_OFFSET,
                    end
                ),
                marker.isDone
            )
        }

        val tags = listOf(DECK).filter {
            "#$it" in text
        }

        return NoteFixtures.entry(
            path,
            metadata = NoteMetadata.NONE.copy(tasks = tasks, textTags = tags)
        )
    }

    // From the box's state to its text: "x] ".
    private const val TASK_TEXT_OFFSET = 3
    private const val DECK = "flashcards"
}
