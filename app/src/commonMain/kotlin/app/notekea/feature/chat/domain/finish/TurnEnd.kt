package app.notekea.feature.chat.domain.finish

import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.guards.NeedlessEnd
import app.notekea.feature.chat.domain.guards.WhichOpen
import app.notekea.feature.chat.domain.language.ReplyLines
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.tools.work.AskUserTool
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.turn.TurnState

internal class TurnEnd(
    finalAnswer: AgentFinalAnswer,
    proposal: ProposalCheck,
    review: ProposalReview,
    isAboutPerson: suspend (task: String) -> Boolean = { false },
    webQueryOf: suspend (words: String) -> String? = { null },
    replyLines: ReplyLines? = null,
    openOf: suspend (state: TurnState, rewrites: List<ActionStep>) -> WhichOpen? = { _, _ -> null }
) {
    val question = EndQuestion(replyLines, openOf)

    private val offer = WebOffer(isAboutPerson, webQueryOf)
    private val answer = EndAnswer(finalAnswer, offer)
    private val beside = AnswerBeside(answer)
    private val card = EndCard(proposal, review, question, answer, beside, offer)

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

                if (isEmpty) concluded(state, summary, report) else card.of(summary, state, report, isCut = isCut)
            }
        }
    }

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

    private suspend fun unchanged(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit
    ): AgentStep = answer.of(
        state,
        summary,
        report,
        answer.fittedOf(state) + Found(NOTHING_CHANGED, FoundOrigin.NO_CHANGE),
        isUnchanged = true
    )

    companion object {
        const val NOTHING_CHANGED =
            "No change was added in this turn, so the notes are as they were. When the task asked for one, " +
                "the answer says so plainly, with what stopped it; it never says a change was made."
    }
}
