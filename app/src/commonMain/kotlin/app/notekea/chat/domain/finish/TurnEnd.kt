package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.guards.NeedlessEnd
import app.notekea.chat.domain.guards.WhichOpen
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState

/**
 * How a turn of the loop ends, by the call that ends it: a question, the card of its changes, or an answer written
 * from what it found. A turn that tried to change the notes and added no change says so.
 */
internal class TurnEnd(
    finalAnswer: AgentFinalAnswer,
    proposal: ProposalCheck,
    review: ProposalReview,
    isAboutPerson: suspend (task: String) -> Boolean = { false },
    webQueryOf: suspend (words: String) -> String? = { null },
    replyLines: ReplyLines? = null,
    openOf: suspend (state: TurnState, rewrites: List<ActionStep>) -> WhichOpen? = { _, _ -> null }
) {
    /** What the code asks the person itself. */
    val question = EndQuestion(replyLines, openOf)

    private val offer = WebOffer(isAboutPerson, webQueryOf)
    private val answer = EndAnswer(finalAnswer, offer)
    private val beside = AnswerBeside(finalAnswer, answer)
    private val card = EndCard(proposal, review, question, answer, beside, offer)

    /**
     * The step the turn ends on; what it shows while it writes its notes or its answer goes to [report]. A call the
     * model had to end on, its steps out or its calls repeated, [isCut] the turn short.
     */
    suspend fun stepOf(
        call: ToolCall,
        tool: ChatTool,
        state: TurnState,
        isCut: Boolean,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        val isAsking = tool.name == AskUserTool.NAME
        val which = if (isAsking) question.inPlaceOf(call, state) else question.whichOf(state)
        if (which != null) return beside.on(which, beside.of(state, call.text(ProposeTool.ANSWER), report), state)

        val isEmpty = state.turn.work.changes
            .isEmpty()

        return when (tool.name) {
            AskUserTool.NAME -> {
                question.askedBy(call, state)
            }

            ProposeTool.NAME -> {
                if (isEmpty) {
                    unchanged(state, "", report)
                } else {
                    card.of(
                        call.text(ProposeTool.SUMMARY),
                        answer = call.text(ProposeTool.ANSWER),
                        state = state,
                        report = report,
                        isCut = isCut
                    )
                }
            }

            else -> {
                val summary = call.text(AnswerTool.TEXT)

                // An answer never drops what the turn added: "recuerda que soy vegetariano" remembered goes on the
                // card, not answered. The changes go on the card.
                if (isEmpty) concluded(state, summary, report) else card.of(summary, state, report, isCut = isCut)
            }
        }
    }

    /**
     * [step], an end that shows no card (the guide's reply, steps shown, the web's sources to pick), unless the turn
     * added changes: then their card, as an answer ends, for that end would drop them unsaid.
     */
    suspend fun cardOr(
        step: AgentStep,
        state: TurnState,
        report: suspend (AgentStep) -> Unit
    ): AgentStep = if (state.turn.work.changes
            .isEmpty()
    ) {
        step
    } else {
        question.whichOf(state) ?: card.of("", state, report)
    }

    /**
     * The end of a turn whose next call could not be read, or whose steps ran out: the model's failure when it did
     * nothing because the model failed, which entry when they are open, the changes it added on the card, an answer
     * from what it found, or stopped.
     */
    suspend fun unread(state: TurnState, report: suspend (AgentStep) -> Unit): AgentStep {
        val hasLooked = state.found.any { it.isResult }
        val failure = state.failures.lastOrNull()

        val isChanged = state.turn.work.changes
            .isNotEmpty()

        val isIdle = !hasLooked && !isChanged
        if (isIdle && failure != null) return AgentStep.Failed(failure)

        val which = question.whichOf(state)

        return when {
            which != null -> {
                which
            }

            isChanged -> {
                card.of("", state, report, isCut = true)
            }

            isIdle -> {
                AgentStep.Stopped(null)
            }

            else -> {
                concluded(state, "", report)
            }
        }
    }

    // The answer of a turn with no change added, written knowing it when one was refused, or asked and never made. One
    // whose searches all came back empty says the notes lack it, which tells of no change either.
    private suspend fun concluded(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit
    ): AgentStep {
        val looked = state.found.filter { it.isResult }
        val isEmptyHanded = looked.isNotEmpty() && looked.all { it.result.isEmpty }
        val isUnmade = NeedlessEnd.isUnmade(state) && !isEmptyHanded

        return if (state.refused.isNotEmpty() || isUnmade) {
            unchanged(state, summary, report)
        } else {
            answer.of(state, summary, report)
        }
    }

    // A turn may end "Lowered the rating to 3 for Atomic Habits and Sapiens" with every set_property refused: the
    // [summary] is what the model concluded, and the answer keeps only what the found text backs.
    private suspend fun unchanged(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit
    ): AgentStep = answer.of(
        state,
        summary,
        report,
        answer.fittedOf(state) + Found(
            NOTHING_CHANGED,
            FoundOrigin.NO_CHANGE
        ),
        isUnchanged = true
    )

    companion object {
        const val NOTHING_CHANGED =
            "No change was added in this turn, so the notes are as they were. When the task asked for one, " +
                "the answer says so plainly, with what stopped it; it never says a change was made."
    }
}
