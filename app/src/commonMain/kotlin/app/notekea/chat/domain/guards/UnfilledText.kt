package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.Placeholders

/**
 * A text added to a note with words left to be filled ("Plant in [Sowing Month]"): never added, as the right line
 * would go beside it on the card, and told once it was added with other words around it.
 */
internal object UnfilledText {
    suspend fun heldOf(call: ToolCall, state: TurnState): String? {
        if (call.name !in ADDING) return null

        val slot = Placeholders.slotIn(
            call.text(ActionField.TEXT.written),
            // What the loop said of it, this check's own word first, writes the slot and is no source of it.
            state
                .found
                .filter { it.isResult }
                .map { it.text } + state.task.text
        ) ?: return null

        // Words left to be filled may be what is asked for; words for it that are not the person's ask for none.
        val blanks = state.turn.fieldsFor(WordsQuestions.BLANKS)?.let { it.values.first().orEmpty() }
        val isHeld = if (blanks == null) state.told.add(Told.BLANK_LEFT, slot) else blanks.isEmpty()
        if (!isHeld) return null

        return "(Not done: the text leaves $slot to be filled, which nothing read says. Write what was found in " +
            "its place, or leave it out.)"
    }

    private val ADDING = setOf(ChangeTools.append.name, ChangeTools.addTask.name, ChangeTools.changeLine.name)
}
