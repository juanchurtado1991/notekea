package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.TextFolder

/**
 * The things the chat's last answer named in bold that a text added from it leaves out: "add them to my reading list"
 * added four of the five books the answer gave, and said nothing of the fifth (the first batch's web 6, 2026-12-16).
 */
internal object AnswerItemsLost {
    /** What the model is told, once, when [step] adds most of what the last answer named and not all, else null. */
    fun heldOf(step: PlannedStep, context: ToolContext): String? {
        val answer = context.lastAnswer
        if (step.kind != ActionKind.APPEND_TEXT || answer == null) return null

        val lines = step[ActionField.TEXT].orEmpty().lines().map { wordsOf(text = it) }

        val named = BOLD
            .findAll(input = answer)
            .map { it.groupValues[1].trim(' ', ':', '*') }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .toList()

        // A line with every word of it says it: "Regular pruning and harvesting" was told as lost from "Regular
        // pruning and frequent harvesting" (suite3 web 5, 2026-12-16).
        val (added, left) = named.partition { item ->
            val words = wordsOf(text = item)
            lines.any { it.containsAll(elements = words) }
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

    private fun wordsOf(text: String): Set<String> = WORD
        .findAll(input = TextFolder.fold(text = text).lowercase())
        .map { it.value }
        .toSet()

    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")
    private val BOLD = Regex(pattern = "\\*\\*([^*\\n]+)\\*\\*")
    private const val LEAST = 2
}
