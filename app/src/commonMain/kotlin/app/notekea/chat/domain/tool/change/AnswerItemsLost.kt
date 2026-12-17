package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * The things the chat's last answer named in bold that a text added from it leaves out: "add them to my reading list"
 * added four of the five books the answer gave, and said nothing of the fifth (the first batch's web 6, 2026-12-16).
 */
internal object AnswerItemsLost {
    /** What the model is told, once, when [step] adds most of what the last answer named and not all, else null. */
    fun heldOf(step: PlannedStep, context: ToolContext): String? {
        val answer = context.lastAnswer
        if (step.kind != ActionKind.APPEND_TEXT || answer == null) return null

        val text = step[ActionField.TEXT].orEmpty().lowercase()

        val named = BOLD
            .findAll(input = answer)
            .map { it.groupValues[1].trim(' ', ':', '*') }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .toList()

        val (added, left) = named.partition {
            it.lowercase() in text
        }

        val isLost =
            left.isNotEmpty() &&
                added.size >= LEAST &&
                added.size > left.size

        if (!isLost) return null

        val isFirst = context.work.warn(about = "answer items")
        if (!isFirst) return null

        return "The last answer also named ${left.joinToString()}. When the task means all of them, add those too; " +
            "when it means only some, call ${ChangeTools.append.name} again with the same text."
    }

    private val BOLD = Regex(pattern = "\\*\\*([^*\\n]+)\\*\\*")
    private const val LEAST = 2
}
