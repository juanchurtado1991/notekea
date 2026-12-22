package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.PlannedStep

/** How an agent's turn ends: the changes it proposes as [steps], or, when nothing is to change, its [summary]. */
data class AgentProposal(
    val summary: String? = null,
    val steps: List<PlannedStep> = emptyList()
)
