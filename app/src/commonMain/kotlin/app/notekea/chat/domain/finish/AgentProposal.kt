package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.PlannedStep

/** The changes a turn proposes, and the line that tells of them on their card. */
data class AgentProposal(
    val steps: List<PlannedStep>,
    val summary: String = ""
)
