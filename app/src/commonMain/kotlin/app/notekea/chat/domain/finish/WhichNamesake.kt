package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.Namesakes
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The question asked in place of a change to one of several notes of one name when nothing the person said means it
 * ([Namesakes]). A line written in one of them alone says which, when no other writes what the request says of it.
 */
internal class WhichNamesake(
    private val turnEnd: TurnEnd,
    private val textsOf: suspend (vaultPath: String, notes: List<NoteEntry>) -> Map<RelativePath, String>
) {
    suspend fun askedOf(call: ToolCall, state: TurnState, tool: ChatTool?): AgentStep.Asked? {
        // Those a new note is written from are not changed.
        val isChange = tool?.effect == ToolEffect.PROPOSES && call.name != ChangeTools.writeNote.name
        if (!isChange) return null

        val named = Namesakes.namedBy(call)

        val doubt = named
            .mapNotNull { Namesakes.doubtOf(it, named, state.turn) }
            .firstOrNull { it.meant.isEmpty() && !isSettled(call, it, state) }
            ?.takeUnless { Namesakes.isAskedEnough(it.group, state.turn) }
            ?: return null

        return turnEnd.question.askedOf(Namesakes.frameOf(doubt, state.turn), state.task, state.context.language)
    }

    // Whether the line [call] changes is of the note it names, and of no other of its name.
    private suspend fun isSettled(call: ToolCall, doubt: Namesakes.Doubt, state: TurnState): Boolean {
        val field = LINES[call.name] ?: return false
        val note = state.turn.noteNamed(call.text(ActionField.NOTE.written)) ?: return false
        val texts = textsOf(state.turn.vaultPath, state.turn.notes.filter { it.file.path in doubt.group })
        val line = call.text(field.written)
        val holding = texts.filterValues { LinePlace.timesIn(it.lines(), line) > 0 }.keys
        val isSettled = holding.singleOrNull() == note && !isSaidOfAnother(line, note, texts, state)
        if (isSettled) state.turn.work.settled += note
        return isSettled
    }

    // Whether a line of another of [texts] writes all that the request says of [line], which the model picked: "the
    // total" is a line of each.
    private fun isSaidOfAnother(
        line: String,
        note: RelativePath,
        texts: Map<RelativePath, String>,
        state: TurnState
    ): Boolean {
        val own = FrameWords.everyOf(line)
        val request = state.task.own
        val said = (FrameWords.of(request) + FrameWords.shortOf(request)).filter { FrameWords.holds(own, it) }

        return (texts - note).values.any { text ->
            text.lines().filter { it.isNotBlank() }.any { other ->
                val words = FrameWords.everyOf(other)
                said.all { FrameWords.holds(words, it) }
            }
        }
    }

    private companion object {
        // Where each says the line, as the note writes it.
        val LINES = mapOf(
            ChangeTools.changeLine.name to ActionField.LINE,
            ChangeTools.completeTask.name to ActionField.TEXT
        )
    }
}
