package app.notekea.chat.presentation.model

import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.understand.WorkKind

/**
 * What a turn sets out to do, as the folded list of its steps is titled: told by the code from the work the router
 * chose and the tools its skill owns, whatever the skill is named (the developer, 2026-12-07).
 */
enum class ChatGoal {
    LOOK, WRITE, CARDS, CHART, ORGANIZE, WEB, APP;

    companion object {
        fun of(kind: WorkKind, tools: Set<String>): ChatGoal = when {
            ChangeTools.makeCards.name in tools -> CARDS
            ChangeTools.makeChart.name in tools -> CHART
            kind == WorkKind.WRITE -> WRITE
            kind == WorkKind.ORGANIZE -> ORGANIZE
            kind == WorkKind.WEB -> WEB
            kind == WorkKind.APP -> APP
            else -> LOOK
        }
    }
}
