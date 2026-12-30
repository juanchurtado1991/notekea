package app.notekea.feature.chat.domain.finish

import app.notekea.feature.chat.domain.actions.PlannedStep

data class AgentProposal(val steps: List<PlannedStep>, val summary: String = "")
