package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.agent.AgentFinalAnswer
import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.Placeholders
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.core.notes.domain.TextFolder

/**
 * A text added to a note with words left to be filled ("Plant in [Sowing Month]"): never added, as the right line
 * went beside it on the card, and told once it was added with other words around it (practice web, 2026-12-17).
 */
internal object UnfilledText {
    fun heldOf(call: ToolCall, state: TurnState): String? {
        val isBlankAsked = BLANK.containsMatchIn(input = TextFolder.fold(text = state.task))
        if (call.name !in ADDING || isBlankAsked) return null

        val slot = Placeholders.slotIn(
            text = call.text(name = ActionField.TEXT.written),
            // What the loop said of it, this check's own word first, writes the slot and is no source of it.
            sources = state.found.filter { AgentFinalAnswer.isResult(entry = it) } + state.task
        ) ?: return null

        return "(Not done: the text leaves $slot to be filled, which nothing read says. Write what was found in " +
            "its place, or leave it out.)"
    }

    // A labelled word list, accents folded: words left to be filled are what is asked for.
    private val BLANK =
        Regex(pattern = "\\b(blanks?|templates?|placeholders?|plantillas?|en blanco|por rellenar|to fill( in)?)\\b")

    private val ADDING =
        setOf(ChangeTools.append.name, ChangeTools.addTask.name, ChangeTools.changeLine.name)
}
