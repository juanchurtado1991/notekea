package app.notekea.feature.suggestions.domain.finders

import app.notekea.core.common.lineNumberAt
import app.notekea.core.common.lineRangeOf
import app.notekea.feature.suggestions.domain.Suggestion
import app.notekea.feature.suggestions.domain.VaultLook

internal class TasksLeftFinder {
    fun of(look: VaultLook): List<Suggestion.TasksLeft> {
        val since = look.today.plusDays(-WEEK_DAYS)

        return look.written.mapNotNull { note ->
            val path = note.file.path

            val date = look.dayOf(path) ?: return@mapNotNull null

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
