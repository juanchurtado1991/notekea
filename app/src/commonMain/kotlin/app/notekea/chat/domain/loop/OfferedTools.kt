package app.notekea.chat.domain.loop

import app.notekea.chat.domain.guards.ChatRules
import app.notekea.chat.domain.guards.Move
import app.notekea.chat.domain.guards.UnsettledEnd
import app.notekea.chat.domain.loop.web.KeptPage
import app.notekea.chat.domain.loop.web.UnreadPage
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.lookup.RecallTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind

/** The tools the model may call next: what the turn has come to leaves some out, or only one. */
internal object OfferedTools {
    /** What a call made again is told: the last one made so is not offered next. */
    const val AGAIN = "again: its result is above."

    // The turn's first call: nothing made or found yet.
    private fun isFirst(state: TurnState): Boolean = state.made.isEmpty() && state.found.isEmpty()

    // The first call of a turn routed to the web's work, with no page it may read.
    private fun isSearchFirst(state: TurnState): Boolean {
        val isPageless = UnreadPage.pagesOf(state = state).isEmpty()

        return state.kind == WorkKind.WEB &&
            isFirst(state = state) &&
            isPageless
    }

    /** What [next], the tools the next call may be, leaves once the turn must end: only those that change or end. */
    fun leftOf(state: TurnState, next: ToolRegistry = state.tools): ToolRegistry =
        if (state.mustEnd) next.ending() else next

    fun of(state: TurnState, isEnding: Boolean): ToolRegistry {
        // Held back for a question it must ask: only that one.
        val asking = state
            .tools
            .only(name = AskUserTool.NAME)
            .takeIf { UnsettledEnd.mustAsk(state = state) }

        if (asking != null) return asking

        // The web's work with no page to read starts by searching: its first call is offered the search alone, so
        // what to do first is not the model's to choose (the E2B ended nine web turns with no search at all).
        val searching = state
            .tools
            .only(name = WebSearchTool.NAME)
            .takeIf { isSearchFirst(state = state) }

        if (searching != null) return searching

        // A page asked to be kept as a note is clipped first: the turn's first call is offered the clip alone.
        val clipping = state
            .tools
            .only(name = ChangeTools.clip.name)
            .takeIf {
                isFirst(state = state) && KeptPage.isAsked(state = state)
            }

        if (clipping != null) return clipping

        // A call just made again is not offered for the next one: the model takes another way.
        val again = state
            .repeated
            .lastOrNull()
            ?.substringBefore(delimiter = ':')
            ?.takeIf {
                state.found.lastOrNull()?.text?.contains(other = AGAIN) == true
            }

        // Recall is offered once something is no longer shown: before, there is nothing to ask back.
        val looking =
            if (state.hidden.isEmpty()) state.tools.without(name = RecallTool.NAME) else state.tools

        val offered = when {
            state.mustStop -> state.tools.ends()
            isEnding -> state.tools.ending()
            else -> looking
        }

        // Of a question nothing left open, or of pages read, nothing is asked back: ask_user is not offered again.
        val unasked = listOf(AskUserTool.NAME).filter {
            Move.ASK !in state.asked && ChatRules.NO_ASKING.any { name -> name in state.told }
        }

        val withheld = offered
            .without(names = listOfNotNull(again) + state.withheld + unasked)
            .takeIf { it.tools.isNotEmpty() }

        return withheld ?: offered
    }
}
