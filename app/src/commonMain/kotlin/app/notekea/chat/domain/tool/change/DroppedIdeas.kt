package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A chart drawn again in the turn without ideas of its [earlier] drawing that the notes read back, held once: the
 * 12B drew the kitchen's FODA whole, then five times more, and the last, kept, had lost five ideas (held-out 7).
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

        // Only what the notes read or the task back: an idea made up and drawn out again is put right, not lost (the
        // arepas' "Serve", third held-out batch 6).
        val backed = (context.reads.texts + context.task).flatMap { wordsOf(idea = it) }

        val backing = listOf(backed.toSet())

        val dropped = ideasOf(script = earlier[ActionField.TEXT].orEmpty()).filter { idea ->
            val words = wordsOf(idea = idea)
            !isKept(words = words, drawn = drawn) && isKept(words = words, drawn = backing)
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

    // The ideas of a chart's script: each step of an arrow, its label left out, so a step put between two loses
    // none; else each line under the headings.
    private fun ideasOf(script: String): List<String> = script
        .lines()
        .filterNot { HEADING.matches(input = it) }
        .flatMap(::stepsOf)
        .filter { it.isNotEmpty() }

    // An arrow's steps, the label after its last step left out (`Paid? -> Ship: yes`); else the line itself.
    private fun stepsOf(line: String): List<String> {
        val idea = line.replace(regex = MARK, replacement = "").trim()
        val parts = idea.split(ARROW)
        if (parts.size == 1) return listOf(idea)
        return parts.map { it.substringBefore(delimiter = ":").trim() }
    }

    private fun wordsOf(idea: String): Set<String> = WORD
        .findAll(input = idea.lowercase())
        .map { it.value }
        .toSet()

    private const val KEPT_PARTS = 3
    private const val KEPT_SHARE = 2
    private const val WARNED = "dropped ideas"
    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")
    private val HEADING = Regex(pattern = "\\s*#.*")
    private val ARROW = Regex(pattern = "-+>")
    private val MARK = Regex(pattern = "^\\s*([-*+]|\\d+[.)])\\s+")
}
