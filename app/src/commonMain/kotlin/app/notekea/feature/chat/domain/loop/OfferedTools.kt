package app.notekea.feature.chat.domain.loop

import app.notekea.feature.chat.domain.guards.NeedlessEnd
import app.notekea.feature.chat.domain.guards.WebChecks
import app.notekea.feature.chat.domain.loop.web.KeptPage
import app.notekea.feature.chat.domain.tools.ToolRegistry
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.lookup.RecallTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.tools.work.AskUserTool
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.understand.WorkKind

internal object OfferedTools {
    private fun isSearchFirst(state: TurnState): Boolean {
        val isPageless = WebChecks.pagesOf(state).isEmpty()

        return state.kind == WorkKind.WEB &&
            state.isFirst &&
            isPageless
    }

    fun leftOf(state: TurnState): ToolRegistry = if (state.mustEnd) state.tools.ending() else state.tools

    fun of(state: TurnState, isEnding: Boolean): ToolRegistry {
        val first = firstOf(state)
        if (first != null) return first

        val fitting = when {
            state.mustStop -> state.tools.ends()
            isEnding -> state.tools.ending()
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

    // A small model may end without searching or clipping, so the first tool is forced.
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

    private fun madeAgainOf(state: TurnState): String? = state
        .found
        .lastOrNull()
        ?.takeIf { it.origin == FoundOrigin.MADE_AGAIN }
        ?.call
        ?.name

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
