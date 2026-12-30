package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.understand.WorkKind

internal object NeedlessEnd {
    fun hasNothingToAsk(state: TurnState): Boolean {
        val isAnswering = state.kind in ANSWERING && !canChange(state)
        return isAnswering && (isSettled(state.frame) || isAnsweredByPages(state))
    }

    private fun isSettled(frame: TaskFrame?): Boolean {
        if (frame == null || frame.isGuessed) return false
        return !frame.isOpen || frame.isAsked
    }

    private fun isAnsweredByPages(state: TurnState): Boolean {
        val hasPages = state.turn.web.pagesRead
            .isNotEmpty()

        return hasPages && state.frame?.isOpen != true
    }

    fun isUnmade(state: TurnState): Boolean = hasNoChange(state) && (isChangeOwed(state) || isNoteOwed(state))

    private fun isChangeOwed(state: TurnState): Boolean =
        state.kind in CHANGING &&
            canChange(state) &&
            !state.reading?.owed.isNullOrEmpty()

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
