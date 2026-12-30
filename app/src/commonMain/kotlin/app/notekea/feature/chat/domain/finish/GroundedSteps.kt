package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.writing.ReadPage

internal object GroundedSteps {
    fun of(
        proposal: AgentProposal,
        read: List<RelativePath>,
        pages: List<String>
    ): AgentProposal {
        val isPageNamed = proposal.steps.any(::namesPage)

        return proposal.copy(
            steps = proposal.steps.map { step ->
                if (step.kind == ActionKind.WRITE_FROM_NOTES) {
                    val notes = step.notes.ifEmpty { read.map { it.bare() } }
                    step.copy(notes = if (isPageNamed) notes else notes + pages)
                } else {
                    step
                }
            }
        )
    }

    private fun namesPage(step: PlannedStep): Boolean =
        step.kind == ActionKind.CLIP_URL || step.notes.any { ReadPage.isAddress(it) }
}
