package app.notekea.chat.domain.loop

import app.notekea.chat.domain.guards.NeedlessEnd
import app.notekea.chat.domain.guards.WebChecks
import app.notekea.chat.domain.loop.web.KeptPage
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.RecallTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind

/** The tools the model may call next: what the turn has come to leaves some out, or only one. */
internal object OfferedTools {
    // The first call of a turn routed to the web's work, with no page it may read.
    private fun isSearchFirst(state: TurnState): Boolean {
        val isPageless = WebChecks.pagesOf(state).isEmpty()

        return state.kind == WorkKind.WEB &&
            state.isFirst &&
            isPageless
    }

    /** The tools the next call may be: once the turn must end, only those that change or end. */
    fun leftOf(state: TurnState): ToolRegistry = if (state.mustEnd) state.tools.ending() else state.tools

    /** The tools offered for the next call; were none left, those that fit the turn, whatever was held back. */
    fun of(state: TurnState, isEnding: Boolean): ToolRegistry {
        val first = firstOf(state)
        if (first != null) return first

        val fitting = when {
            state.mustStop -> state.tools.ends()

            isEnding -> state.tools.ending()

            // Recall is offered once something is no longer shown: before, there is nothing to ask back.
            state.hidden.isEmpty() -> state.tools.without(RecallTool.NAME)

            else -> state.tools
        }

        val needless = AskUserTool.NAME.takeIf { NeedlessEnd.hasNothingToAsk(state) }
        val leftOut = listOfNotNull(madeAgainOf(state), needless) + state.withheld + endsLeftOut(state, isEnding)

        return fitting
            .without(names = leftOut)
            .takeIf { it.tools.isNotEmpty() }
            ?: fitting
    }

    // The one tool a turn starts by, when what to do first is not the model's to choose: the search of the web's work
    // with no page to read, as a small model may end with none, and the clip of a page asked to be kept as a note.
    private fun firstOf(state: TurnState): ToolRegistry? {
        val searching = state
            .tools
            .only(name = WebSearchTool.NAME)
            .takeIf { isSearchFirst(state) }

        val clipping = state
            .tools
            .only(name = ChangeTools.clip.name)
            .takeIf { KeptPage.isNext(state) }

        return searching ?: clipping
    }

    // The tool of a call just made again: not offered for the next one, the model takes another way.
    private fun madeAgainOf(state: TurnState): String? = state
        .found
        .lastOrNull()
        ?.takeIf { it.origin == FoundOrigin.MADE_AGAIN }
        ?.call
        ?.name

    // The ends that do not fit the turn as it stands: none fits while the web asked for is still to search, a
    // proposal has nothing to show with no change added, and an answer would only show the changes added.
    private fun endsLeftOut(state: TurnState, isEnding: Boolean): List<String> {
        val hasBoth = state.tools[AnswerTool.NAME] != null && state.tools[ProposeTool.NAME] != null

        val hasChanges = state.turn.work.changes
            .isNotEmpty()

        return when {
            !isEnding && WebChecks.isSearchDue(state) -> listOf(AnswerTool.NAME, ProposeTool.NAME)
            !hasBoth -> emptyList()
            hasChanges -> listOf(AnswerTool.NAME)
            else -> listOf(ProposeTool.NAME)
        }
    }
}
