package app.notekea.feature.suggestions.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFixtures
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.text.NoteText

object SuggestionFixtures {
    val TODAY = CalendarDate(2026, 12, 5)

    fun lookOf(texts: Map<String, String>, attachments: List<String> = emptyList()): VaultLook = VaultLook(
        texts.map { (path, text) -> entryOf(path, text) },
        texts
            .mapKeys { RelativePath(it.key) }
            .mapValues {
                NoteText(it.value, it.value.lowercase())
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
                text.substring(marker.stateIndex + TASK_TEXT_OFFSET, end),
                marker.isDone
            )
        }

        val tags = listOf(DECK).filter {
            "#$it" in text
        }

        return NoteFixtures.entry(path, metadata = NoteMetadata.NONE.copy(tasks = tasks, textTags = tags))
    }

    // Offset from the box's state to the task's text, over "x] ".
    private const val TASK_TEXT_OFFSET = 3
    private const val DECK = "flashcards"
}
