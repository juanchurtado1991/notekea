package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.guards.AnswerFigures
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.AnswerCited

/** The answer to a question asked beside a change, which stands whatever becomes of the change. */
internal class AnswerBeside(private val finalAnswer: AgentFinalAnswer, private val endAnswer: EndAnswer) {
    /**
     * The [answer] the model gave, cleaned as any other is: one with a figure no tool gave, beside one a tool did, is
     * written again from what was found, and stands as it was when nothing is written.
     */
    suspend fun of(
        state: TurnState,
        answer: String,
        report: suspend (AgentStep) -> Unit
    ): String {
        if (answer.isBlank()) return ""
        val isMadeUp = AnswerFigures.workedFor(answer, state) != null

        val again = if (isMadeUp) {
            endAnswer.written(state, answer, report).text
        } else {
            ""
        }

        val text = again
            .ifEmpty { finalAnswer.cleaned(answer, state.found, state.task) }
            .ifEmpty { answer }

        return AnswerCited.inAnswer(text, state.turn.web.pagesRead)
    }

    /**
     * [end] with the answer [beside] it, and the figures nothing backs: the answer's, and those of the lines a card
     * adds, held as the answer was.
     */
    fun on(end: AgentStep, beside: String, state: TurnState): AgentStep {
        val figures = AnswerFigures.madeUpIn(beside, state).distinct()

        return when (end) {
            is AgentStep.Proposed -> {
                val added = state.turn.work.changes
                    .filter { it.kind == ActionKind.APPEND_TEXT }
                    .mapNotNull { it[ActionField.TEXT] }
                    .flatMap { AnswerFigures.madeUpIn(it, state) }

                end.copy(unbacked = (figures + added).distinct(), isAnswer = beside.isNotEmpty())
            }

            is AgentStep.Asked -> {
                end.copy(beside = beside, unbacked = figures)
            }

            is AgentStep.Finished -> {
                end.copy(beside = beside, unbacked = figures)
            }

            is AgentStep.Stopped -> {
                end.copy(beside = beside, unbacked = figures)
            }

            else -> {
                end
            }
        }
    }
}
