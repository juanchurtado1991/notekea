package app.notekea.feature.chat.domain.finish

import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.guards.AnswerFigures
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.writing.AnswerCited

internal class EndAnswer(private val finalAnswer: AgentFinalAnswer, private val offer: WebOffer) {
    suspend fun of(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit,
        found: List<Found>? = null,
        isUnchanged: Boolean = false
    ): AgentStep {
        val written = written(state, summary, report, found, isUnchanged)
        if (written.failure != null) return AgentStep.Failed(written.failure)
        val text = AnswerCited.inAnswer(written.text, state.turn.web.pagesRead, state.links)
        val told = written.copy(text)
        val pages = TurnSources.pagesOf(text, state.turn.web.pagesRead)
        val isLacking = pages.isEmpty() && isLacked(told, state)
        val offered = offer.under(state, isLacking)

        return AgentStep.Finished(
            text,
            TurnSources.tablesOf(
                text,
                state.turn.tables,
                state.frame?.takeUnless { it.isGuessed }?.meant
            ),
            sourcesOf(told, state),
            pages,
            offered.isMade,
            state.isPrivate,
            offered.topic,
            AnswerFigures.madeUpIn(text, state),
            state.turn.web.problem,
            assumed = state.found.flatMap { it.result.assumed }.distinct(),
            isCut = written.isCut,
            readInPart = readInPart(told, state)
        )
    }

    // A "not found" rests on all that was read, whichever note was meant.
    fun readInPart(answer: FoundAnswer, state: TurnState): List<String> {
        val inPart = state.turn.reads.inPart
        val sources = sourcesOf(answer, state).map { it.note }
        val restsOn = if (AnswerPrompt.isNotFoundReply(answer.text)) inPart else sources.filter { it in inPart }

        return restsOn.map { it.nameWithoutExtension }.distinct()
    }

    private fun sourcesOf(answer: FoundAnswer, state: TurnState): List<AnswerSource> {
        val pages = TurnSources.pagesOf(answer.text, state.turn.web.pagesRead)

        return TurnSources.of(
            answer.text,
            state.turn.passages,
            state.turn.reads.read,
            state.short.isNotEmpty() && !isLacked(answer, state),
            state.turn.reads.related,
            state.frame?.meant.takeIf { pages.isEmpty() && isMeantRead(state) }
        )
    }

    suspend fun written(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit,
        found: List<Found>? = null,
        isUnchanged: Boolean = false
    ): FoundAnswer {
        val drafted = summary.ifBlank { state.drafts.lastOrNull().orEmpty() }

        return finalAnswer.written(
            state.task,
            found ?: fittedOf(state),
            summary,
            state.memory.map { it.text },
            { report(AgentStep.Writing(answer = it)) },
            state.context.language,
            AnswerFigures.workedFor(drafted, state) ?: drafted,
            state.turn.web.pagesRead
                .isNotEmpty(),
            isOfNoNote(state),
            state.frame?.count == FrameCount.EVERY,
            state.short,
            isMeantRead(state),
            isUnchanged,
            { AnswerFigures.madeUpIn(it, state) }
        )
    }

    suspend fun fittedOf(state: TurnState): List<Found> {
        val fitted = state.budget.fit(Found.textsOf(state.found), state.dropped)
        return Found.fittedOf(fitted, state.found)
    }

    private fun isMeantRead(state: TurnState): Boolean {
        val frame = state.frame ?: return false
        val isSure = !frame.isGuessed || frame.meant == state.turn.openNote
        return isSure && frame.meant in state.turn.reads.opened
    }

    private fun isLacked(answer: FoundAnswer, state: TurnState): Boolean {
        if (AnswerPrompt.isNotFoundReply(answer.text)) return true

        return when (answer.held) {
            Held.ALL -> false
            Held.PART, Held.NOTHING -> true
            null -> isOfNoNote(state)
        }
    }

    private fun isOfNoNote(state: TurnState): Boolean =
        state.frame?.count == FrameCount.NONE &&
            state.turn.web.pagesRead
                .isEmpty() &&
            !AnswerFigures.isWorked(state)
}
