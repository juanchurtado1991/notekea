package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.PlannedStep

/** The changes a turn proposes, the line that tells of them on their card, and the [language] they are written in. */
data class AgentProposal(
    val steps: List<PlannedStep>,
    val summary: String = "",
    val language: String? = null
)
