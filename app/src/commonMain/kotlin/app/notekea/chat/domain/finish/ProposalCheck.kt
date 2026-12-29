package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.UrlsNamed
import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.web.domain.PageProblem

/**
 * A proposal as the card shows it: the changes checked against the vault ([CheckPlanUseCase]) and their text written
 * out ([ComposeNotesUseCase]), the writing [report]ed as it goes; or why it cannot be shown.
 */
class ProposalCheck(
    private val checkPlan: CheckPlanUseCase,
    private val composeNotes: ComposeNotesUseCase,
    private val linkCheck: LinkCheck = LinkCheck.NOT_ITSELF
) {
    /** How the turn ends on [proposal]'s steps: proposed, finished when the notes hold nothing for them, or stopped. */
    suspend fun stepOf(
        proposal: AgentProposal,
        unreadable: List<String>,
        task: TurnTask,
        vault: ProposalVault,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        // A page is clipped only from an address the task itself writes: a note or a page read on the way cannot
        // have the agent fetch an address of its own, with what it read in it.
        // The pages the person asks for, never one a file attached names.
        val shaped = UrlsNamed.shaped(proposal.steps, WebAsked.pagesOf(task).joinToString("\n"))

        // The notes it read to write from held no text: it says so, and writes no note from what it knows. A request
        // that gives the note its text has what to write.
        val isWrittenBlind =
            unreadable.isNotEmpty() &&
                task.given == null &&
                shaped.any { it.kind in ActionKind.ONE_NEW_NOTE }

        if (isWrittenBlind) {
            return AgentStep.Stopped(ActionProblem.NothingToRead(unreadable))
        }

        val planned = when (
            val plan = checkPlan(
                shaped,
                vault.notes,
                vault.openNote,
                vault.pages,
                vault.charts
            )
        ) {
            is Outcome.Success -> plan.value
            is Outcome.Failure -> return AgentStep.Stopped(plan.error)
        }

        // A folder's cards are made note by note, each note's on its own card line.
        // The same note's cards asked twice (a note and then its folder) are made once.
        val checked = planned
            .flatMap { oneNoteEach(it) }
            .distinctBy { step ->
                if (step.kind == ActionKind.MAKE_CARDS) step.notes else step
            }

        // A folder's cards of a folder with no note: nothing to propose.
        if (checked.isEmpty()) return AgentStep.Stopped(ActionProblem.NoCards)

        return writtenOf(
            checked,
            task,
            vault,
            proposal.summary,
            report
        )
    }

    // The changes [checked] written out for the card. A change that could not be written is left out and said; the
    // others are still proposed. Nothing written stops the turn.
    private suspend fun writtenOf(
        checked: List<ActionStep>,
        task: TurnTask,
        vault: ProposalVault,
        summary: String,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        if (checked.any { it.kind.isComposed }) report(AgentStep.Writing())

        // Cards asked of several notes ("study cards of WordPress"): a note that backs none is left out, and the turn
        // stops only when none backs any.
        val isOfSeveral = checked.count { it.kind == ActionKind.MAKE_CARDS } > 1

        val composed = mutableListOf<ActionStep>()
        val failures = mutableListOf<ActionProblem>()

        checked.forEach { step ->
            // A change of a note only a change left out would have made is left out with it.
            val isOrphan = OrphanSteps.isOrphan(
                step,
                vault.notes,
                composed
            )

            val isOrphaned = failures.isNotEmpty() && isOrphan
            if (isOrphaned) return@forEach

            // A link between notes unrelated in meaning is left out, said under the card.
            if (!isLinkable(step, task, vault)) {
                failures += ActionProblem.Unrelated
                return@forEach
            }

            val written = composeNotes(
                step,
                task,
                vault.path,
                vault.notes,
                composed,
                vault.drawn,
                vault.links,
                { report(AgentStep.Writing(it)) }
            )

            val failure = written.errorOrNull()
                ?: written.valueOrNull()?.let { RewrittenLines.problemOf(it, composed) }

            val isLeftOut = isOfSeveral && failure == ActionProblem.NoCards

            // A question to the person (which pages to clip, a browser to read them) or the model failing ends the
            // turn, whatever was written.
            val isTurnEnd =
                failure is ActionProblem.SectionAsked ||
                    failure is ActionProblem.Failed ||
                    (failure as? ActionProblem.PageFailed)?.reason == PageProblem.NO_BROWSER

            if (isTurnEnd) return AgentStep.Stopped(failure)

            when {
                written is Outcome.Success && failure == null -> composed += written.value
                failure != null && !isLeftOut -> failures += failure
            }
        }

        // A note about what the notes do not hold ends as an answer that found nothing, with the web offered when the
        // turn has not read it yet.
        val isNotInNotes = composed.isEmpty() && failures.firstOrNull() == ActionProblem.NotInNotes

        if (isNotInNotes) {
            return AgentStep.Finished(
                "",
                isWebOffered = vault.pages.isEmpty()
            )
        }

        if (composed.isEmpty()) {
            return AgentStep.Stopped(failures.firstOrNull() ?: ActionProblem.NoCards)
        }

        return AgentStep.Proposed(
            composed,
            summary,
            failures.distinct()
        )
    }

    private suspend fun isLinkable(
        step: ActionStep,
        task: TurnTask,
        vault: ProposalVault
    ): Boolean {
        val note = step.notes.singleOrNull()
        val target = step.target

        val isLink =
            step.kind == ActionKind.LINK_NOTES &&
                note != null &&
                target != null

        if (!isLink) return true

        // The two notes the person names are linked however far apart in meaning: the check is of the model's choice.
        val check = if (isNamed(note, target, task, vault.openNote)) LinkCheck.NOT_ITSELF else linkCheck
        return check.isRelated(vault, note, target)
    }

    // Whether the person's words write the names of both notes, or of one that is linked with the open note.
    private fun isNamed(
        note: RelativePath,
        target: RelativePath,
        task: TurnTask,
        openNote: RelativePath?
    ): Boolean {
        val said = phraseOf(task.words)

        val (written, unwritten) = listOf(note, target).partition {
            phraseOf(it.nameWithoutExtension) in said
        }

        return written.isNotEmpty() && unwritten.all { it == openNote }
    }

    // Its words with a space around each, so a name is found only whole: "RAM" is not in "program".
    private fun phraseOf(text: String): String = TextFolder.words(text).joinToString(" ", " ", " ")

    private fun oneNoteEach(step: ActionStep): List<ActionStep> {
        if (step.kind != ActionKind.MAKE_CARDS) return listOf(step)
        return step.notes.map { step.copy(notes = listOf(it)) }
    }
}
