package app.notekea.feature.chat.presentation.model

import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.understand.WorkKind

enum class ChatGoal {
    LOOK,
    WRITE,
    CARDS,
    CHART,
    ORGANIZE,
    WEB,
    APP;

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
