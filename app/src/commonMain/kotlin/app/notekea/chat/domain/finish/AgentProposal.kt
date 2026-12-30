package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.PlannedStep

data class AgentProposal(val steps: List<PlannedStep>, val summary: String = "")
