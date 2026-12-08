package app.notekea.chat.presentation.model

import app.notekea.chat.domain.loop.route.WorkKind

/**
 * What a turn sets out to do, as the folded list of its steps is titled: told by the code from the work and the skill
 * the router chose, never written by the model (the developer, 2026-12-07).
 */
enum class ChatGoal {
    LOOK, WRITE, CARDS, CHART, ORGANIZE, WEB, APP;

    companion object {
        private const val CARDS_SKILL = "study cards"
        private const val CHART_SKILL = "flowchart"

        fun of(kind: WorkKind, skill: String?): ChatGoal = when {
            skill == CARDS_SKILL -> CARDS
            skill == CHART_SKILL -> CHART
            kind == WorkKind.WRITE -> WRITE
            kind == WorkKind.ORGANIZE -> ORGANIZE
            kind == WorkKind.WEB -> WEB
            kind == WorkKind.APP -> APP
            else -> LOOK
        }
    }
}
