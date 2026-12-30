package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.work.Told

internal object UnwrittenWords {
    fun of(tool: String, step: PlannedStep, context: ToolContext): String? {
        val tag = step[ActionField.TAG]
            ?.let { MarkdownSyntax.tagNameOf(it, true) }
            ?.takeIf {
                it.lowercase() !in context.task.text.lowercase()
            }

        val property = step[ActionField.PROPERTY]?.takeIf {
            !MemoryLines.says(context.task.text, it)
        }

        val unwritten = tag ?: property ?: return null

        if (isHeld(step, context)) return null
        if (!context.work.told.add(Told.UNWRITTEN_WORDS, tool)) return null

        val own = if (tag == null) ownOf(step, context) else ""

        return "$tool: not added yet. The task does not write \"$unwritten\".$own When the task names it, use its " +
            "words as the task writes them; if the task leaves it to you, call $tool again."
    }

    private fun ownOf(step: PlannedStep, context: ToolContext): String {
        val paths = step.notes.mapNotNull { context.noteNamed(it) }.toSet()

        val keys = context
            .notes
            .filter {
                it.file.path in paths
            }.flatMap { it.metadata.properties }
            .map { it.key }
            .distinct()

        if (keys.isEmpty()) return ""

        return " The notes have ${keys.joinToString()}: when one of those says what the task means, " +
            "call ${step.kind.written} with it."
    }

    private fun isHeld(step: PlannedStep, context: ToolContext): Boolean {
        val property = step[ActionField.PROPERTY] ?: return false

        return step.notes.isNotEmpty() && step.notes.all { name ->
            val path = context.noteNamed(name)

            context
                .notes
                .firstOrNull { it.file.path == path }
                ?.metadata
                ?.properties
                ?.any { it.key == property } == true
        }
    }
}
