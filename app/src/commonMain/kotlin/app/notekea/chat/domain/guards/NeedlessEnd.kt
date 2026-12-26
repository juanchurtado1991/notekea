package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.LineMatch
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.WorkKind

/** An end with nothing behind it: a question with nothing to ask, or an answer to a change asked and not made. */
internal object NeedlessEnd {
    /**
     * Whether nothing is left to ask the person: the turn only answers, and its frame leaves nothing open, the person
     * was asked, or its pages are read. A note the model only guessed settles nothing.
     */
    fun hasNothingToAsk(state: TurnState): Boolean {
        val isAnswering = state.kind in ANSWERING && !canChange(state)
        val frame = state.frame

        val isSettled =
            frame != null &&
                !frame.isGuessed &&
                (!frame.isOpen || frame.isAsked)

        val hasPages = state.turn.web.pagesRead
            .isNotEmpty()

        return isAnswering && (isSettled || (hasPages && frame?.isOpen != true))
    }

    /** A question the person answered already, or one between notes the one the task means is among. */
    fun askedOf(call: ToolCall, state: TurnState): String? {
        val frame = state.frame ?: return null
        val options = AskUserTool.optionsOf(call)

        val isRepeated =
            frame.isAsked &&
                options.isNotEmpty() &&
                options.none { LineMatch.of(frame.options, it) == LineMatch.None }

        if (isRepeated) return ANSWERED

        val meant = frame.takeIf { !it.isOpen && !it.isGuessed }?.meant ?: return null
        val offered = options.map { state.turn.noteNamed(it) }
        val isSettled = meant in offered && null !in offered

        return if (isSettled) "(Not asked: the task means ${meant.bare()}. Do it with that note.)" else null
    }

    /** Whether a change or a note asked is still owed ([Asked.owed]) and the turn has added none. */
    fun isUnmade(state: TurnState): Boolean = hasNoChange(state) && (isChangeOwed(state) || isNoteOwed(state))

    private fun isChangeOwed(state: TurnState): Boolean =
        state.kind in CHANGING &&
            canChange(state) &&
            !state.reading?.owed.isNullOrEmpty()

    private fun isNoteOwed(state: TurnState): Boolean =
        state.tools[ChangeTools.clip.name] != null && state.reading?.owes?.isInNote == true

    private fun canChange(state: TurnState): Boolean = state.tools.tools.any { it.effect == ToolEffect.PROPOSES }

    private fun hasNoChange(state: TurnState): Boolean = state.turn.work.changes
        .isEmpty()

    private val ANSWERING = setOf(WorkKind.ASK, WorkKind.WEB)
    private val CHANGING = setOf(WorkKind.WRITE, WorkKind.ORGANIZE)

    private const val ANSWERED = "(Not asked: the person answered that already. Go by their answer.)"
}
