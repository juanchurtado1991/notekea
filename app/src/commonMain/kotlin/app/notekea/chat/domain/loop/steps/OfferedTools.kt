package app.notekea.chat.domain.loop.steps

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.checks.TurnChecks
import app.notekea.chat.domain.loop.checks.UnsettledEnd
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.web.KeptPage
import app.notekea.chat.domain.loop.web.UnreadPage
import app.notekea.chat.domain.tool.ToolRegistry
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.lookup.RecallTool
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.domain.tool.work.AskUserTool

/** The tools the model may call next: what the turn has come to leaves some out, or only one. */
internal object OfferedTools {
    /** What a call made again is told: the last one made so is not offered next. */
    const val AGAIN = "again: its result is above."

    /** What a change made again is told when the proposal holds it: refused, or of a shared name, it does not. */
    const val IN_PROPOSAL = "is in the proposal: it was $AGAIN"

    // The turn's first call: nothing made or found yet.
    private fun isFirst(state: TurnState): Boolean = state.made.isEmpty() && state.found.isEmpty()

    // The first call of a turn routed to the web's work, with no page it may read.
    private fun isSearchFirst(state: TurnState): Boolean {
        val isPageless = UnreadPage.pagesOf(state = state).isEmpty()

        return state.kind == WorkKind.WEB &&
            isFirst(state = state) &&
            isPageless
    }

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
                state.found.lastOrNull()?.contains(other = AGAIN) == true
            }

        // Recall is offered once something is no longer shown: before, there is nothing to ask back.
        val looking =
            if (state.hidden.isEmpty()) state.tools.without(name = RecallTool.NAME) else state.tools

        // A change made again that the proposal holds: the model takes its work as done, so the next call may only end
        // it. Offered the changes still, the E4B drew a chart nobody asked for after its cards (Mac probe). One refused
        // again is not held, and is corrected with every tool.
        val isChangedAgain = again != null && state.found.last().contains(other = IN_PROPOSAL)

        val offered = when {
            state.mustStop || isChangedAgain -> state.tools.ends()
            isEnding -> state.tools.ending()
            else -> looking
        }

        // Of a question nothing left open, or of pages read, nothing is asked back: ask_user is not offered again.
        val unasked = listOf(AskUserTool.NAME).filter {
            TurnChecks.NO_ASKING in state.told
        }

        val withheld = (listOfNotNull(again) + state.withheld + unasked)
            .fold(initial = offered) { left, name -> left.without(name = name) }
            .takeIf { it.tools.isNotEmpty() }

        return withheld ?: offered
    }
}
