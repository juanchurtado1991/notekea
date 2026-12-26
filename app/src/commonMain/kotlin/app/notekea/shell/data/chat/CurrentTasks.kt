package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.frame.NoteEntries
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

    /** The tasks of [text] that [step] may mean: of one written in several parts of the note, those of its section. */
    fun meantBy(step: ActionStep, text: String): List<NoteTask> {
        val tasks = of(text)
        val same = tasks.filter { !it.isDone && it.text.trim() == step.text?.trim() }
        if (step.section != null || same.size < 2) return tasks

        val body = NoteDocument.fromText(text).body
        val sections = NoteEntries.sectionsOf(body.lines())

        return same.filter { task ->
            sections[body.take(task.stateIndex).count { it == StringPatterns.NEW_LINE_CHAR }] == step.section
        }
    }
}
