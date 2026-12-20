package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.domain.markdown.InlineMarks
import app.notekea.core.notes.domain.MarkdownLineStripper
import app.notekea.core.notes.domain.TextFolder

/**
 * The things the chat's last answer named in bold that a text added from it leaves out: "add them to my reading list"
 * may add four of the five books the answer gave, and say nothing of the fifth.
 */
internal object AnswerItemsLost {
    /** What the model is told, once, when [step] adds most of what the last answer named and not all, else null. */
    fun heldOf(step: PlannedStep, context: ToolContext): String? {
        val answer = context.lastAnswer
        if (step.kind != ActionKind.APPEND_TEXT || answer == null) return null

        val lines = step[ActionField.TEXT].orEmpty().lines().map { wordsOf(text = it) }

        // Each name as its words read: no emphasis inside the bold (`**_Dune_**` is "Dune").
        val named = InlineMarks.BOLD
            .findAll(input = answer)
            .map {
                STRIPPER
                    .strip(
                        line = it.groupValues[2],
                        ranges = emptyList()
                    )
                    .text
                    .trim(' ', ':')
            }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .toList()

        // A line with every word of it says it: "Regular pruning and harvesting" is not lost from "Regular pruning and
        // frequent harvesting".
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

    private fun wordsOf(text: String): Set<String> = TextFolder.words(text = text).toSet()

    private const val LEAST = 2
    private val STRIPPER = MarkdownLineStripper()
}
