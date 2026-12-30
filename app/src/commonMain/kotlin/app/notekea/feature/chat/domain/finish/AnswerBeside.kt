package app.notekea.feature.chat.domain.finish

import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.guards.AnswerFigures
import app.notekea.feature.chat.domain.prompt.ToolTraces
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.writing.AnswerCited

internal class AnswerBeside(private val endAnswer: EndAnswer) {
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
            .ifEmpty { ToolTraces.without(answer) }
            .ifEmpty { answer }

        return AnswerCited.inAnswer(text, state.turn.web.pagesRead, state.links)
    }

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
