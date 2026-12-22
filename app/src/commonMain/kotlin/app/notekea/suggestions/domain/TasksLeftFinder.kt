package app.notekea.suggestions.domain

import app.notekea.core.domain.lineNumberAt
import app.notekea.core.domain.lineRangeOf
import app.notekea.core.notes.domain.templates.DailyNotes

/** The daily notes of the last week, before today, that still hold open tasks: one suggestion a note. */
internal class TasksLeftFinder {
    private val dailyNotes = DailyNotes()

    fun of(look: VaultLook): List<Suggestion.TasksLeft> {
        val since = look.today.plusDays(-WEEK_DAYS)

        return look.written.mapNotNull { note ->
            val path = note.file.path

            val date = dailyNotes.dateOf(
                path,
                look.daily
            ) ?: return@mapNotNull null

            val isLastWeek = date >= since && date < look.today
            val open = note.metadata.tasks.filterNot { it.isDone }
            if (!isLastWeek || open.isEmpty()) return@mapNotNull null
            val body = look.texts[path]?.body.orEmpty()

            val line = body.lineNumberAt(open.first().stateIndex)
            val place = body.lineRangeOf(line)
            Suggestion.TasksLeft(path, date, open, line, place)
        }
    }

    private companion object {
        const val WEEK_DAYS = 7L
    }
}
