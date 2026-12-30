package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

internal object FolderWhole {
    fun isSeveral(step: PlannedStep, context: ToolContext): Boolean {
        val isChanged = step.kind != ActionKind.WRITE_FROM_NOTES

        return isChanged &&
            step.notes.size > 1 &&
            !isNamed(step, context)
    }

    private fun isNamed(step: PlannedStep, context: ToolContext): Boolean {
        val named = step
            .notes
            .map { it.removeSuffix(RelativePath.MARKDOWN_EXTENSION) }
            .toSet()

        val folder = named
            .map { it.substringBeforeLast('/', "") }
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

        val name = folder.substringAfterLast('/')
        val isWritten = WordRun.isIn(name, context.task.text)

        val target = step[ActionField.TARGET]?.trim('/')?.substringAfterLast(delimiter = '/')
        val isSource = target == null || TextFolder.words(target) != TextFolder.words(name)

        return named == inFolder &&
            isWritten &&
            isSource
    }
}
