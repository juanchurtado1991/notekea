package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.guards.FolderMembers
import app.notekea.feature.chat.domain.language.SpokenLanguage
import app.notekea.feature.chat.domain.loop.web.WebAsked
import app.notekea.feature.chat.domain.prompt.ToolTraces
import app.notekea.feature.chat.domain.tools.change.TemplateNote
import app.notekea.feature.chat.domain.tools.change.UnkeptHour
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.understand.AskedChange
import app.notekea.feature.chat.domain.writing.AnswerCited

internal class EndCard(
    private val proposal: ProposalCheck,
    private val review: ProposalReview,
    private val question: EndQuestion,
    private val endAnswer: EndAnswer,
    private val answerBeside: AnswerBeside,
    private val offer: WebOffer
) {
    suspend fun of(
        summary: String,
        state: TurnState,
        report: suspend (AgentStep) -> Unit,
        answer: String = "",
        isCut: Boolean = false
    ): AgentStep {
        val fitted = endAnswer.fittedOf(state)
        val unasked = review.review(state, Found.textsOf(fitted))

        val beside = answerBeside.of(state, answer, report)

        val said = when {
            beside.text.isNotEmpty() -> beside.text
            unasked.isNotEmpty() -> ""
            else -> ToolTraces.ofChange(summary).takeUnless { isOtherLanguage(it, state) }.orEmpty()
        }

        val card = proposed(
            state,
            said,
            listOfNotNull(
                unasked.takeIf { it.isNotEmpty() }?.let { ActionProblem.NotesUnasked(it) },
                ActionProblem.NotesUnreviewed.takeIf { review.isLeftUndone(state) },
                ActionProblem.MembersUnread.takeIf { FolderMembers.of(state)?.areOthersUnread == true },
                ActionProblem.EndedEarly.takeIf { isCut }
            ),
            report
        )

        val rewrites = (card as? AgentStep.Proposed)?.steps.orEmpty().filter { it.kind == ActionKind.REWRITE_NOTE }
        val end = if (rewrites.isEmpty()) card else question.whichOf(state, rewrites = rewrites) ?: card
        return answerBeside.on(end, beside, state)
    }

    private suspend fun proposed(
        state: TurnState,
        summary: String,
        told: List<ActionProblem>,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        val grounded = GroundedSteps.of(
            AgentProposal(
                AnswerCited.of(
                    TemplateNote.dated(state.turn.work.changes, state.turn),
                    state.turn.lastAnswer,
                    state.turn.web.pagesRead,
                    state.task.text
                ),
                summary
            ),
            state.turn.reads.sources,
            pagesOf(state)
        )

        val step = proposal.stepOf(
            grounded,
            state.turn.reads.blind,
            state.task,
            ProposalVault(
                state.turn.vaultPath,
                state.turn.notes,
                state.turn.openNote,
                state.turn.web.pagesRead,
                drawnOf(state.context),
                state.turn.charts,
                state.links
            ),
            report
        )

        return when (step) {
            is AgentStep.Proposed -> toldOf(step, state).let { it.copy(leftOut = it.leftOut + told) }
            is AgentStep.Finished -> offer.onEmpty(step, state)
            else -> step
        }
    }

    private fun toldOf(step: AgentStep.Proposed, state: TurnState): AgentStep.Proposed {
        val unasked = state.turn.work.daysLeftOut
            .takeIf { it.isNotEmpty() }
            ?.let { ActionProblem.DayUnasked(it) }

        val hour = UnkeptHour.toldOf(state.reading?.timed.orEmpty(), step.steps, state.turn.phrases, state.turn.today)
        val isReminder = AskedChange.REMINDER in state.reading?.changes.orEmpty()
        val isTask = step.steps.any { it.kind == ActionKind.ADD_TASK }

        val alert = hour ?: ActionProblem.NoReminders.takeIf { isReminder && isTask }
        val leftOut = step.leftOut + listOfNotNull(unasked, alert)
        return step.copy(leftOut = leftOut, webProblem = state.turn.web.problem)
    }

    private fun pagesOf(state: TurnState): List<String> {
        val read = state.turn.web.pagesRead
            .map { it.address }

        return WebAsked.pagesOf(state.task.newest).filter { it in read }
    }

    private fun drawnOf(context: ActionContext): Set<RelativePath> = context
        .lastNotes
        .filter { it.endsWith(ChartFile.EXTENSION) }
        .mapTo(HashSet()) { RelativePath(it) }

    private fun isOtherLanguage(summary: String, state: TurnState): Boolean {
        val language = state.context.language ?: return false

        val names = state.turn.work.changes.flatMap { step ->
            step.notes.map { it.substringAfterLast("/") } +
                listOfNotNull(step[ActionField.TITLE], step[ActionField.FOLDER])
        }

        val words = names.fold(summary) { text, name ->
            text.replace(name, " ")
        }

        val said = SpokenLanguage.of(QUOTED.replace(words, " ")) ?: return false

        return said != language
    }

    private companion object {
        val QUOTED = Regex("(?<!\\w)'[^\\n]+?'(?!\\w)|\"[^\"\\n]+\"|“[^”\\n]+”|«[^»\\n]+»")
    }
}
