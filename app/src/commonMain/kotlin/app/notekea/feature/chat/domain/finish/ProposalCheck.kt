package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.Outcome
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.actions.UrlsNamed
import app.notekea.feature.chat.domain.loop.web.WebAsked
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase

class ProposalCheck(private val checkPlan: CheckPlanUseCase, private val composeNotes: ComposeNotesUseCase) {
    suspend fun stepOf(
        proposal: AgentProposal,
        unreadable: List<String>,
        task: TurnTask,
        vault: ProposalVault,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        // A page is clipped only from an address the task itself writes, so a read note cannot exfiltrate through a
        // fetch.
        val shaped = UrlsNamed.shaped(proposal.steps, WebAsked.pagesOf(task).joinToString("\n"))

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

        val checked = planned
            .flatMap { oneNoteEach(it) }
            .distinctBy { step ->
                if (step.kind == ActionKind.MAKE_CARDS) step.notes else step
            }

        if (checked.isEmpty()) return AgentStep.Stopped(ActionProblem.NoCards)

        return writtenOf(
            checked,
            task,
            vault,
            proposal.summary,
            report
        )
    }

    private suspend fun writtenOf(
        checked: List<ActionStep>,
        task: TurnTask,
        vault: ProposalVault,
        summary: String,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        if (checked.any { it.kind.isComposed }) report(AgentStep.Writing())

        val isOfSeveral = checked.count { it.kind == ActionKind.MAKE_CARDS } > 1

        val composed = mutableListOf<ActionStep>()
        val failures = mutableListOf<ActionProblem>()

        checked.forEach { step ->
            val isOrphan = OrphanSteps.isOrphan(
                step,
                vault.notes,
                composed
            )

            val isOrphaned = failures.isNotEmpty() && isOrphan
            if (isOrphaned) return@forEach

            val isToItself = step.kind == ActionKind.LINK_NOTES && step.notes.singleOrNull() == step.target
            if (isToItself) {
                failures += ActionProblem.LinkToItself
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

        val isNotInNotes = composed.isEmpty() && failures.firstOrNull() == ActionProblem.NotInNotes

        if (isNotInNotes) {
            return AgentStep.Finished("", isWebOffered = vault.pages.isEmpty())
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

    private fun oneNoteEach(step: ActionStep): List<ActionStep> {
        if (step.kind != ActionKind.MAKE_CARDS) return listOf(step)
        return step.notes.map { step.copy(notes = listOf(it)) }
    }
}
