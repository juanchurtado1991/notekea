package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.core.notes.domain.RelativePath

/** A proposal's note written from notes it does not name is written from those the agent read. */
internal object GroundedSteps {
    fun of(proposal: AgentProposal, read: List<RelativePath>): AgentProposal {
        val names = read.map { it.bare() }

        return proposal.copy(
            steps = proposal.steps.map { step ->
                val isUnnamed = step.kind == ActionKind.WRITE_FROM_NOTES && step.notes.isEmpty()
                if (isUnnamed) step.copy(notes = names) else step
            }
        )
    }
}
