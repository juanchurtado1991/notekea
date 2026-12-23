package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.notes.domain.RelativePath

/**
 * A proposal's note written from notes it does not name is written from those the agent read; one that names no page is
 * written from the [pages] the task writes and the turn read too, unless the proposal keeps a page whole.
 */
internal object GroundedSteps {
    fun of(
        proposal: AgentProposal,
        read: List<RelativePath>,
        pages: List<String>
    ): AgentProposal {
        val isKept = proposal.steps.any { it.kind == ActionKind.CLIP_URL }

        return proposal.copy(
            steps = proposal.steps.map { step ->
                if (step.kind == ActionKind.WRITE_FROM_NOTES) {
                    val notes = step.notes.ifEmpty { read.map { it.bare() } }
                    val isOfPage = isKept || notes.any { ReadPage.isAddress(it) }
                    step.copy(notes = if (isOfPage) notes else notes + pages)
                } else {
                    step
                }
            }
        )
    }
}
