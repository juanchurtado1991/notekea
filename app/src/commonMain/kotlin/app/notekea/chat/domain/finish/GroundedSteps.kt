package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.writing.PastedText
import app.notekea.chat.domain.writing.Placeholders
import app.notekea.core.notes.domain.RelativePath

/**
 * A proposal's notes written from what the agent read, not from what the model knows: a note it creates after
 * reading notes is written from those notes, read whole (the developer's smoke of 2026-11-14: a table of a
 * contract's pros and cons came as examples to replace).
 */
internal object GroundedSteps {
    /** The steps whose text the model writes. */
    val WRITTEN = setOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES)

    fun of(proposal: AgentProposal, read: List<RelativePath>, task: String): AgentProposal {
        if (read.isEmpty()) return proposal

        val names = read.map { it.bare() }

        // A request that gives the note its text (`PastedText`) has it written as the person wrote it, whatever was
        // read on the way; written from the notes, the card would show the model's text in its place.
        val isPasted = PastedText.of(request = task) != null

        return proposal.copy(
            steps = proposal.steps.map { step ->
                // A note asked for empty (no text to write) stays empty, whatever was read on the way.
                val isFree =
                    step.kind == ActionKind.CREATE_NOTE &&
                        !isPasted &&
                        step[ActionField.TEMPLATE] == null &&
                        step[ActionField.TEXT] != null

                val isUnnamed = step.kind == ActionKind.WRITE_FROM_NOTES && step.notes.isEmpty()

                when {
                    isFree -> {
                        step.copy(
                            kind = ActionKind.WRITE_FROM_NOTES,
                            fields = step.fields + (ActionField.TEXT to whatOf(step = step)),
                            notes = names
                        )
                    }

                    isUnnamed -> {
                        step.copy(notes = names)
                    }

                    else -> {
                        step
                    }
                }
            }
        )
    }

    // What to write, in the model's words; the note itself written there as placeholders, before anything was read
    // to write it from, says only its title.
    private fun whatOf(step: PlannedStep): String {
        val title = step[ActionField.TITLE].orEmpty()

        return step[ActionField.TEXT]?.takeIf {
            !Placeholders.isIn(text = it, sources = emptyList()) && it.length <= MAX_WHAT
        }
            ?: title
    }

    private const val MAX_WHAT = 300
}
