package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.Placeholders
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.change.ChangeTools

/**
 * A text added to a note with words left to be filled ("Plant in [Sowing Month]"): held once, as the right line was
 * then added beside it and both went on the card (practice web, 2026-12-17).
 */
internal object UnfilledText {
    fun heldOf(call: ToolCall, state: TurnState): String? {
        if (call.name !in ADDING) return null

        val slot = Placeholders.slotIn(
            text = call.text(name = ActionField.TEXT.written),
            sources = state.found + state.task
        ) ?: return null

        val held =
            "(Not done: the text leaves $slot to be filled, which nothing read says. Write what was found in " +
                "its place, or leave it out.)"

        return held.takeIf { state.told.add(element = "$TOLD $slot") }
    }

    private val ADDING =
        setOf(ChangeTools.append.name, ChangeTools.addTask.name, ChangeTools.changeLine.name)

    private const val TOLD = "unfilled text"
}
