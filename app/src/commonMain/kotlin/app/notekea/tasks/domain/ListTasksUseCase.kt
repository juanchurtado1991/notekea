package app.notekea.tasks.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.tasks.NoteTask

/**
 * The vault's tasks as the Tasks tab shows them, from the note cache: by note, in name order, each
 * note's in its text's order; or by date, the earliest first, with [TaskWhen.THIS_WEEK] the seven days after [today].
 */
class ListTasksUseCase {
    private val names = NaturalNameComparator()

    operator fun invoke(
        view: TaskView,
        notes: Collection<NoteEntry>,
        today: CalendarDate
    ): TaskList {
        val withTasks = notes.filter { it.metadata.tasks.isNotEmpty() }

        val inView = withTasks.filter { isInView(it, view) }.sortedWith(
            compareBy(names) { it.file.path.nameWithoutExtension }
        )

        val all = inView.flatMap { note ->
            note.metadata.tasks.map {
                TaskRow(
                    note.file.path,
                    it,
                    whenOf(it, today)
                )
            }
        }

        val shown = all.filter {
            view.showsDone || !it.task.isDone
        }

        val groups = if (view.grouping == TaskGrouping.NOTE) {
            byNote(shown, all)
        } else {
            byDate(shown)
        }

        return TaskList(
            groups,
            all.count { !it.task.isDone },
            all.size,
            withTasks
                .flatMapTo(destination = HashSet()) { it.folders }
                .sortedWith(names),
            withTasks
                .flatMapTo(destination = HashSet()) { it.allTags }
                .sortedWith(names)
        )
    }

    private fun isInView(note: NoteEntry, view: TaskView): Boolean =
        (view.folder == null || view.folder in note.folders) &&
            (view.tag?.let(note::hasTag) ?: true)

    /** The [rows] shown under their notes, each with how many of [all] its tasks are done. */
    private fun byNote(rows: List<TaskRow>, all: List<TaskRow>): List<TaskGroup> {
        val ofNote = all.groupBy { it.path }

        return rows.groupBy { it.path }.map { (path, found) ->
            val tasks = ofNote.getValue(path)

            TaskGroup.OfNote(
                path,
                found,
                tasks.count { it.task.isDone },
                tasks.size
            )
        }
    }

    private fun byDate(rows: List<TaskRow>): List<TaskGroup> {
        val groups = rows.groupBy { it.due }

        return TaskWhen.entries.mapNotNull { date ->
            groups[date]?.let { found ->
                TaskGroup.OfDate(
                    date,
                    found.sortedBy { it.task.date }
                )
            }
        }
    }

    private fun whenOf(task: NoteTask, today: CalendarDate): TaskWhen {
        val date = task.date

        return when {
            task.isDone -> TaskWhen.DONE
            date == null -> TaskWhen.NO_DATE
            date < today -> TaskWhen.OVERDUE
            date == today -> TaskWhen.TODAY
            date <= today.plusDays(WEEK_DAYS) -> TaskWhen.THIS_WEEK
            else -> TaskWhen.LATER
        }
    }

    private companion object {
        const val WEEK_DAYS = 7L
    }
}
