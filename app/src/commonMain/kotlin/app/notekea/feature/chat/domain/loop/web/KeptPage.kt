package app.notekea.feature.chat.domain.loop.web

import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.understand.Writes

internal object KeptPage {
    fun isAsked(state: TurnState): Boolean =
        state.writes == Writes.NEW_NOTE &&
            !isNoteNamed(state) &&
            WebAsked.isOnePageGiven(state.task)

    fun isNext(state: TurnState): Boolean = state.isFirst && isAsked(state)

    private fun isNoteNamed(state: TurnState): Boolean {
        val meant = state.frame?.meant ?: return false
        return WebAsked.names(meant.nameWithoutExtension, state.task)
    }
}
