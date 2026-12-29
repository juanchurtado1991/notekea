package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.prompt.ToolTraces
import app.notekea.chat.domain.tools.change.TemplateNote
import app.notekea.chat.domain.tools.change.UnkeptHour
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.writing.AnswerCited
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.RelativePath

/** The card of the changes a turn added, once reviewed, checked and written out. */
internal class EndCard(
    private val proposal: ProposalCheck,
    private val review: ProposalReview,
    private val question: EndQuestion,
    private val endAnswer: EndAnswer,
    private val answerBeside: AnswerBeside,
    private val offer: WebOffer
) {
    /**
     * The card of what the review left: a [summary] written before it would tell of notes the card no longer changes.
     * [answer] is that of a question asked beside the changes, and [isCut] says the turn was cut short.
     */
    suspend fun of(
        summary: String,
        state: TurnState,
        report: suspend (AgentStep) -> Unit,
        answer: String = "",
        isCut: Boolean = false
    ): AgentStep {
        val fitted = endAnswer.fittedOf(state)
        val unasked = review.review(state, Found.textsOf(fitted))

        // Said alone: the card shows the changes.
        val beside = answerBeside.of(state, answer, report)

        val said = when {
            beside.isNotEmpty() -> beside
            unasked.isNotEmpty() -> ""
            else -> ToolTraces.ofChange(summary).takeUnless { isOtherLanguage(it, state) }.orEmpty()
        }

        val card = proposed(
            state,
            said,
            listOfNotNull(
                unasked.takeIf { it.isNotEmpty() }?.let { ActionProblem.NotesUnasked(it) },
                ActionProblem.EndedEarly.takeIf { isCut }
            ),
            report
        )

        val rewrites = (card as? AgentStep.Proposed)?.steps.orEmpty().filter { it.kind == ActionKind.REWRITE_NOTE }
        val end = if (rewrites.isEmpty()) card else question.whichOf(state, rewrites = rewrites) ?: card
        return answerBeside.on(end, beside, state)
    }

    /**
     * The changes the turn added, checked against the vault and written out for the card, with what is [told] under
     * them; the notes it read are what a note it writes is written from.
     */
    private suspend fun proposed(
        state: TurnState,
        summary: String,
        told: List<ActionProblem>,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        val grounded = GroundedSteps.of(
            AgentProposal(
                // A note from a template dated once every change is known: the day read may be a task's.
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

    // The due days, the hour and the alert left out, told on the card after the whole changes left out.
    private fun toldOf(step: AgentStep.Proposed, state: TurnState): AgentStep.Proposed {
        val unasked = state.turn.work.daysLeftOut
            .takeIf { it.isNotEmpty() }
            ?.let { ActionProblem.DayUnasked(it) }

        val hour = UnkeptHour.toldOf(state.reading?.timed.orEmpty(), step.steps, state.turn.today)
        val isReminder = AskedChange.REMINDER in state.reading?.changes.orEmpty()
        val isTask = step.steps.any { it.kind == ActionKind.ADD_TASK }

        // The hour left out says already that nothing will alert.
        val alert = hour ?: ActionProblem.NoReminders.takeIf { isReminder && isTask }
        val leftOut = step.leftOut + listOfNotNull(unasked, alert)
        return step.copy(leftOut = leftOut, webProblem = state.turn.web.problem)
    }

    // The pages the newest message writes that the turn read: what it asks of them is written from them.
    private fun pagesOf(state: TurnState): List<String> {
        val read = state.turn.web.pagesRead
            .map { it.address }

        return WebAsked.pagesOf(state.task.newest).filter { it in read }
    }

    // The charts the last answer drew: only those are changed when drawn again, never one the person drew.
    private fun drawnOf(context: ActionContext): Set<RelativePath> = context
        .lastNotes
        .filter { it.endsWith(ChartFile.EXTENSION) }
        .mapTo(HashSet()) { RelativePath(it) }

    // A line told in another language than the person's, the names of the notes it changes aside ("Moved
    // Recetas de la abuela to Cocina" is English) and what it quotes of them too: left out, the card says the
    // changes in the app's words. A line too short to tell is kept.
    private fun isOtherLanguage(summary: String, state: TurnState): Boolean {
        val language = state.context.language ?: return false

        val names = state.turn.work.changes.flatMap { step ->
            step.notes.map { it.substringAfterLast("/") } +
                listOfNotNull(step[ActionField.TITLE], step[ActionField.FOLDER])
        }

        val words = names.fold(summary) { text, name ->
            text.replace(name, " ")
        }

        val said = SpokenLanguage.of(
            QUOTED.replace(words, " ")
        ) ?: return false

        return said != language
    }

    private companion object {
        // 'Mix the flour…', a line of an English note told of in Spanish; an apostrophe opens no quote.
        val QUOTED = Regex(
            "(?<!\\w)'[^\\n]+?'(?!\\w)|\"[^\"\\n]+\"|“[^”\\n]+”|«[^»\\n]+»"
        )
    }
}
