package app.notekea.shell.data.chat

import app.notekea.core.domain.LineEnds
import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.data.NoteTaskCollector
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.tasks.NoteTask

/**
 * A note's tasks read from its current text, as the plan's index is a snapshot from before it: tasks the plan added and
 * identical lines need the current text. Read as the index reads them ([NoteTaskCollector]), indexes into the note's
 * body.
 */
internal object CurrentTasks {
    fun of(text: String): List<NoteTask> {
        val collector = NoteTaskCollector()

        NoteDocument
            .fromText(text = text)
            .body
            .split(StringPatterns.NEW_LINE_CHAR)
            .forEach { line ->
                val written = line.removeSuffix(LineEnds.RETURN)
                collector.read(written, line.removePrefix(written) + StringPatterns.NEW_LINE)
            }

        return collector.tasks
    }
}
