package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.RelativePath

/**
 * Every note of a folder the task names: "mueve las ideas a la carpeta Projects" means all of Ideas, one folder read
 * as one note by the task's frame (suite3 34, 4-bit batch 17e, 2026-12-12: it asked which of the two).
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

        val name = Regex.escape(literal = folder.substringAfterLast(delimiter = '/').lowercase())
        val word = Regex(pattern = "\\b$name\\b")
        val isWritten = word.containsMatchIn(input = context.task.lowercase())

        return named == inFolder && isWritten
    }
}
