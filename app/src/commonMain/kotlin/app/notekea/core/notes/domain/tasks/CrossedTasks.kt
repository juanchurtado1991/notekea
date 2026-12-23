package app.notekea.core.notes.domain.tasks

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.nameKeyOf

/**
 * The tasks done unlike the note they are about says it is. A task is about a note when its whole text is that note's
 * name, as a link reads; a name two notes share is none's, and with two checkbox properties nothing tells which counts.
 */
object CrossedTasks {
    fun of(notes: Collection<NoteEntry>): List<CrossedTask> {
        val byName = notes.groupBy { nameKeyOf(it.file.path.nameWithoutExtension) }

        return notes.flatMap { list ->
            list.metadata.tasks.mapNotNull { task ->
                byName[nameIn(task)]?.singleOrNull()?.let { crossedOf(list, task, it) }
            }
        }
    }

    // A scanned task's text has no brackets; one written `[[Dune]]` is the same.
    private fun nameIn(task: NoteTask): String = nameKeyOf(MarkdownPatterns.targetOf(task.text).trim())

    private fun crossedOf(list: NoteEntry, task: NoteTask, named: NoteEntry): CrossedTask? {
        val (property, isChecked) = checkboxOf(named) ?: return null
        if (isChecked == task.isDone) return null
        return CrossedTask(list, named, property, task.isDone)
    }

    private fun checkboxOf(note: NoteEntry): Pair<String, Boolean>? = note
        .metadata
        .properties
        .mapNotNull { property ->
            (property.value as? PropertyValue.Checkbox)?.let { property.key to it.isChecked }
        }.singleOrNull()
}
