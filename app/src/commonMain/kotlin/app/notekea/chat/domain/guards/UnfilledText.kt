package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.Placeholders

/**
 * A text added to a note with words left to be filled ("Plant in [Sowing Month]"): never added, as the right line
 * went beside it on the card, and told once it was added with other words around it (practice web, 2026-12-17).
 */
internal object UnfilledText {
    suspend fun heldOf(call: ToolCall, state: TurnState): String? {
        if (call.name !in ADDING) return null

        val slot = Placeholders.slotIn(
            text = call.text(name = ActionField.TEXT.written),
            // What the loop said of it, this check's own word first, writes the slot and is no source of it.
            sources = state.found.filter { AgentFinalAnswer.isResult(entry = it) } + state.task
        ) ?: return null

        // Words left to be filled may be what is asked for.
        val blanks = state.turn.wordsFor(question = WordsQuestions.BLANKS)
        val isHeld = if (blanks == null) state.told.add(element = slot) else blanks.isEmpty()
        if (!isHeld) return null

        return "(Not done: the text leaves $slot to be filled, which nothing read says. Write what was found in " +
            "its place, or leave it out.)"
    }

    private val ADDING =
        setOf(ChangeTools.append.name, ChangeTools.addTask.name, ChangeTools.changeLine.name)
}
