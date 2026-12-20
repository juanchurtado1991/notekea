package app.notekea.shell.data.chat

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.data.NoteTaskCollector
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.tasks.NoteTask

/**
 * A note's tasks read from its text as it is now, where the plan's index is a snapshot from before it: a task the
 * plan added could not be ticked, and of two identical lines both ticks went to the first (T15). They are read as the
 * index reads them ([NoteTaskCollector]), indexes into the note's body, as the Tasks tab's check reads them.
 */
internal object CurrentTasks {
    fun of(text: String): List<NoteTask> {
        val collector = NoteTaskCollector()

        NoteDocument
            .fromText(text = text)
            .body
            .split(StringPatterns.NEW_LINE_CHAR)
            .forEach(collector::read)

        return collector.tasks
    }
}
