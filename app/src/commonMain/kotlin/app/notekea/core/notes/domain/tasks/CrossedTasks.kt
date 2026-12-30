package app.notekea.core.notes.domain.tasks

import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.frontmatter.PropertyValue

object CrossedTasks {
    fun of(notes: Collection<NoteEntry>): List<CrossedTask> {
        val byName = notes.groupBy { nameKeyOf(it.file.path.nameWithoutExtension) }

        return notes.flatMap { list ->
            list.metadata.tasks.mapNotNull { task ->
                byName[nameIn(task)]?.singleOrNull()?.let { crossedOf(list, task, it) }
            }
        }
    }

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
