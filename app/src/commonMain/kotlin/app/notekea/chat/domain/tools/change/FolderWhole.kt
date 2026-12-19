package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.RelativePath

/**
 * Every note of a folder the task names: "mueve las ideas a la carpeta Projects" means all of Ideas, one folder read
 * as one note by the task's frame (suite3 34, 4-bit batch 17e, 2026-12-12: it asked which of the two). Its own
 * notes, not its subfolders'. A task whose words only happen to write the folder's name is a gap still open.
 */
internal object FolderWhole {
    /**
     * Whether [step] changes several notes, not every note of one folder whose name the task writes. A new note's
     * notes are what it is written from, not what it changes.
     */
    fun isSeveral(step: PlannedStep, context: ToolContext): Boolean {
        val isChanged = step.kind != ActionKind.WRITE_FROM_NOTES

        return isChanged &&
            step.notes.size > 1 &&
            !isNamed(step = step, context = context)
    }

    // Every note of one folder, and no other, and the task writes that folder's name.
    private fun isNamed(step: PlannedStep, context: ToolContext): Boolean {
        val named = step
            .notes
            .map { it.removeSuffix(suffix = RelativePath.MARKDOWN_EXTENSION) }
            .toSet()

        val folder = named
            .map { it.substringBeforeLast(delimiter = '/', missingDelimiterValue = "") }
            .distinct()
            .singleOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: return false

        val inFolder = context
            .notes
            .map { it.file.path }
            .filter { it.parent?.value == folder }
            .map { it.bare() }
            .toSet()

        // Its name, in the task's words as a run of them, accents and case aside: "Diseño", "Recetas de cocina".
        val name = MemoryLines.wordsOf(text = folder.substringAfterLast(delimiter = '/'))
        val said = MemoryLines.wordsOf(text = context.task)
        val isWritten = name.isNotEmpty() && said.windowed(size = name.size).any { it == name }

        // A folder the notes go to is no folder they are taken from: "move the note to Ideas".
        val target = step[ActionField.TARGET]?.trim('/')?.substringAfterLast(delimiter = '/')
        val isSource = target == null || MemoryLines.wordsOf(text = target) != name

        return named == inFolder &&
            isWritten &&
            isSource
    }
}
