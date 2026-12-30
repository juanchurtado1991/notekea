package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.writing.Placeholders

internal object UnfilledText {
    suspend fun heldOf(call: ToolCall, state: TurnState): String? {
        if (call.name !in ADDING) return null

        val slot = Placeholders.slotIn(
            call.text(ActionField.TEXT.written),
            state
                .found
                .filter { it.isResult }
                .map { it.text } + state.task.text
        ) ?: return null

        val blanks = state.turn.fieldsFor(WordsQuestions.BLANKS)?.let { it.values.first().orEmpty() }
        val isHeld = if (blanks == null) state.told.add(Told.BLANK_LEFT, slot) else blanks.isEmpty()
        if (!isHeld) return null

        return "(Not done: the text leaves $slot to be filled, which nothing read says. Write what was found in " +
            "its place, or leave it out.)"
    }

    private val ADDING = setOf(ChangeTools.append.name, ChangeTools.addTask.name, ChangeTools.changeLine.name)
}
