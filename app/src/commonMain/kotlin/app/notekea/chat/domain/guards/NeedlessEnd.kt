package app.notekea.chat.domain.guards

import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.WorkKind

/** An end with nothing behind it: a question with nothing to ask, or an answer to a change asked and not made. */
internal object NeedlessEnd {
    /**
     * Whether nothing is left to ask the person: the turn only answers, and its frame leaves nothing open, the person
     * was asked, or its pages are read. A note the model only guessed settles nothing, nor does a frame of no note.
     */
    fun hasNothingToAsk(state: TurnState): Boolean {
        val isAnswering = state.kind in ANSWERING && !canChange(state)
        return isAnswering && (isSettled(state.frame) || isAnsweredByPages(state))
    }

    private fun isSettled(frame: TaskFrame?): Boolean {
        if (frame == null || frame.isGuessed) return false
        val isMeant = frame.notes.isNotEmpty() || frame.isEvery
        return isMeant && (!frame.isOpen || frame.isAsked)
    }

    private fun isAnsweredByPages(state: TurnState): Boolean {
        val hasPages = state.turn.web.pagesRead
            .isNotEmpty()

        return hasPages && state.frame?.isOpen != true
    }

    /** Whether a change or a note asked is still owed ([Asked.owed]) and the turn has added none. */
    fun isUnmade(state: TurnState): Boolean = hasNoChange(state) && (isChangeOwed(state) || isNoteOwed(state))

    private fun isChangeOwed(state: TurnState): Boolean =
        state.kind in CHANGING &&
            canChange(state) &&
            !state.reading?.owed.isNullOrEmpty()

    // Of a turn that reads the web and may write what it says.
    private fun isNoteOwed(state: TurnState): Boolean =
        state.tools[FetchTool.NAME] != null &&
            canChange(state) &&
            state.reading?.owes?.isInNote == true

    private fun canChange(state: TurnState): Boolean = state.tools.tools.any { it.effect == ToolEffect.PROPOSES }

    private fun hasNoChange(state: TurnState): Boolean = state.turn.work.changes
        .isEmpty()

    private val ANSWERING = setOf(WorkKind.ASK, WorkKind.WEB)
    private val CHANGING = setOf(WorkKind.WRITE, WorkKind.ORGANIZE)
}
