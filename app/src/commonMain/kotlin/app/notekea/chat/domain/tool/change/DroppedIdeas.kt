package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A chart drawn again in the turn that leaves out ideas its [earlier] drawing had, held once with them named: the
 * 12B drew the kitchen's FODA whole, then drew it five times more, and the last, kept, had lost five ideas
 * (held-out 7, batch 16).
 */
internal object DroppedIdeas {
    /** What [tool] says when [step] draws the [earlier] chart again without some of its ideas, else null. */
    fun heldOf(
        step: PlannedStep,
        context: ToolContext,
        tool: String,
        earlier: PlannedStep?
    ): String? {
        val isRedrawn = step.kind == ActionKind.CREATE_CHART && earlier?.kind == step.kind
        if (!isRedrawn) return null

        val drawn = ideasOf(script = step[ActionField.TEXT].orEmpty()).map { wordsOf(idea = it) }

        val dropped = ideasOf(script = earlier[ActionField.TEXT].orEmpty()).filter { idea ->
            !isKept(words = wordsOf(idea = idea), drawn = drawn)
        }

        val isHeld = dropped.isNotEmpty() && context.work.warn(about = WARNED)
        if (!isHeld) return null

        return "$tool: not added yet. This drawing leaves out what the earlier one had: " +
            "${dropped.joinToString(separator = "; ")}. If the task drops them, call $tool again as it is; " +
            "else draw it with them."
    }

    // An idea is kept by a line holding two thirds of its words: "Budget of 4500" keeps "Budget of 4500 allocated".
    private fun isKept(words: Set<String>, drawn: List<Set<String>>): Boolean = drawn.any { line ->
        val held = words.count { word ->
            word in line
        }

        held * KEPT_PARTS >= words.size * KEPT_SHARE
    }

    // The ideas of a chart's script: its lines that are not headings, their marks left out.
    private fun ideasOf(script: String): List<String> = script
        .lines()
        .map { it.trim() }
        .filter { line ->
            line.isNotEmpty() && !line.startsWith(prefix = "#")
        }
        .map { it.trimStart('-', '*', '•', ' ') }
        .filter { it.isNotEmpty() }

    private fun wordsOf(idea: String): Set<String> = WORD
        .findAll(input = idea.lowercase())
        .map { it.value }
        .toSet()

    private const val KEPT_PARTS = 3
    private const val KEPT_SHARE = 2
    private const val WARNED = "dropped ideas"
    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")
}
