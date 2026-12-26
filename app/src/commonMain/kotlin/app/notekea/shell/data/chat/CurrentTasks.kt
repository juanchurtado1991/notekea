package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.writing.LinePlace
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

    /** The tasks of [text] that are the one [step] names, done or not: never another that holds its words. */
    fun writtenAs(step: ActionStep, text: String): List<NoteTask> =
        TaskMatch.writtenAs(meantBy(step, text), step.text.orEmpty()) { TaskMatch.textOf(it) }

    /** The tasks of [text] that [step] may mean: those where its line may be ([LinePlace]). */
    fun meantBy(step: ActionStep, text: String): List<NoteTask> {
        val body = NoteDocument.fromText(text).body
        val places = LinePlace.under(body.lines(), step.text.orEmpty(), step.section).map { it.index }.toSet()

        return of(text).filter { task ->
            body.take(task.stateIndex).count { it == StringPatterns.NEW_LINE_CHAR } in places
        }
    }
}
