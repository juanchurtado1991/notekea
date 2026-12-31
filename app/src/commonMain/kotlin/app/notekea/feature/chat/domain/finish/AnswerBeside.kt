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
    ): FoundAnswer {
        if (answer.isBlank()) return FoundAnswer("")
        val isMadeUp = AnswerFigures.workedFor(answer, state) != null

        val again = if (isMadeUp) {
            endAnswer.written(state, answer, report).takeIf { it.text.isNotEmpty() }
        } else {
            null
        }

        val told = again ?: FoundAnswer(ToolTraces.without(answer).ifEmpty { answer })
        val cited = told.copy(AnswerCited.inAnswer(told.text, state.turn.web.pagesRead, state.links))
        return cited.copy(readInPart = endAnswer.readInPart(cited, state))
    }

    fun on(end: AgentStep, beside: FoundAnswer, state: TurnState): AgentStep {
        val figures = AnswerFigures.madeUpIn(beside.text, state).distinct()

        return when (end) {
            is AgentStep.Proposed -> {
                val added = state.turn.work.changes
                    .filter { it.kind == ActionKind.APPEND_TEXT }
                    .mapNotNull { it[ActionField.TEXT] }
                    .flatMap { AnswerFigures.madeUpIn(it, state) }

                end.copy(
                    unbacked = (figures + added).distinct(),
                    isAnswer = beside.text.isNotEmpty(),
                    isCut = beside.isCut,
                    readInPart = beside.readInPart
                )
            }

            is AgentStep.Asked -> {
                end.copy(
                    beside = beside.text,
                    unbacked = figures,
                    isCut = beside.isCut,
                    readInPart = beside.readInPart
                )
            }

            is AgentStep.Finished -> {
                end.copy(
                    beside = beside.text,
                    unbacked = figures,
                    isCut = beside.isCut,
                    readInPart = (end.readInPart + beside.readInPart).distinct()
                )
            }

            is AgentStep.Stopped -> {
                end.copy(
                    beside = beside.text,
                    unbacked = figures,
                    isCut = beside.isCut,
                    readInPart = beside.readInPart
                )
            }

            else -> {
                end
            }
        }
    }
}
