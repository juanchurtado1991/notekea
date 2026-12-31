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

        val isLacked = isLacked(written.copy(text), state)

        val pages = TurnSources.pagesOf(text, state.turn.web.pagesRead)

        val sources = TurnSources.of(
            text,
            state.turn.passages,
            state.turn.reads.read,
            state.short.isNotEmpty() && !isLacked,
            state.turn.reads.related,
            state.frame?.meant.takeIf { pages.isEmpty() && isMeantRead(state) }
        )

        val isLacking = pages.isEmpty() && isLacked
        val offered = offer.under(state, isLacking)

        return AgentStep.Finished(
            text,
            TurnSources.tablesOf(
                text,
                state.turn.tables,
                state.frame?.takeUnless { it.isGuessed }?.meant
            ),
            sources,
            pages,
            offered.isMade,
            state.isPrivate,
            offered.topic,
            AnswerFigures.madeUpIn(text, state),
            state.turn.web.problem,
            assumed = state.found.flatMap { it.result.assumed }.distinct(),
            isCut = written.isCut,
            readInPart = readInPart(sources, isLacking, state)
        )
    }

    // A "not said" that names no note rests on all that was read.
    private fun readInPart(sources: List<AnswerSource>, isLacking: Boolean, state: TurnState): List<String> {
        val inPart = state.turn.reads.inPart
        val isOfAll = isLacking && sources.isEmpty()
        val restsOn = if (isOfAll) inPart else sources.map { it.note }.filter { it in inPart }

        return restsOn.map { it.nameWithoutExtension }.distinct()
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
