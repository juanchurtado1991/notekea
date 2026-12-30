package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.markdown.InlineMarks
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.core.notes.domain.text.MarkdownLineStripper
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.work.Told

internal object AnswerItemsLost {
    fun heldOf(step: PlannedStep, context: ToolContext): String? {
        val answer = context.lastAnswer
        if (step.kind != ActionKind.APPEND_TEXT || answer == null) return null

        val lines = step[ActionField.TEXT].orEmpty().lines().map { wordsOf(it) }

        val named = InlineMarks
            .boldWordsIn(text = answer)
            .map {
                STRIPPER
                    .strip(line = it, ranges = emptyList())
                    .text
                    .trim(' ', ':')
            }.filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

        val (added, left) = named.partition { item ->
            val words = wordsOf(item)
            lines.any { it.containsAll(words) }
        }

        val isLost =
            left.isNotEmpty() &&
                added.size >= LEAST &&
                added.size > left.size

        if (!isLost) return null

        val isFirst = context.work.told.add(Told.ANSWER_ITEMS)
        if (!isFirst) return null

        return "The last answer also named ${left.joinToString()}. When the task means all of them, add those too; " +
            "when it means only some, call ${ChangeTools.append.name} again with the same text."
    }

    private fun wordsOf(text: String): Set<String> = TextFolder.words(text).toSet()

    private const val LEAST = 2
    private val STRIPPER = MarkdownLineStripper()
}
