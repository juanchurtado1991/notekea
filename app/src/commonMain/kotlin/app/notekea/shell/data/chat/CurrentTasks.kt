package app.notekea.shell.data.chat

import app.notekea.core.common.LineEnds
import app.notekea.core.common.StringPatterns
import app.notekea.core.notes.data.NoteTaskCollector
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.TaskMatch
import app.notekea.feature.chat.domain.writing.LinePlace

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

    fun writtenAs(step: ActionStep, text: String): List<NoteTask> =
        TaskMatch.writtenAs(meantBy(step, text), step.text.orEmpty()) { TaskMatch.textOf(it) }

    fun meantBy(step: ActionStep, text: String): List<NoteTask> {
        val body = NoteDocument.fromText(text).body
        val places = LinePlace.under(body.lines(), step.text.orEmpty(), step.section).map { it.index }.toSet()

        return of(text).filter { task ->
            body.take(task.stateIndex).count { it == StringPatterns.NEW_LINE_CHAR } in places
        }
    }
}
