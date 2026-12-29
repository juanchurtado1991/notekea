package app.notekea.chat.domain.finish

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.guards.AnswerFigures
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.AnswerCited

/** The answer a turn ends on, written from what it found, with its sources and what the notes lack. */
internal class EndAnswer(private val finalAnswer: AgentFinalAnswer, private val offer: WebOffer) {
    /**
     * The answer written from what the turn [found] (all it found, as far as the context goes, unless said), shown as
     * it is written ([report]), with the tables and the sources of the notes it is from; the call's own
     * [summary] when it looked nothing up.
     */
    suspend fun of(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit,
        found: List<Found>? = null,
        isUnchanged: Boolean = false
    ): AgentStep {
        val written = written(state, summary, report, found, isUnchanged)
        if (written.failure != null) return AgentStep.Failed(written.failure)
        val links = state.links
        val cited = { said: String -> AnswerCited.inAnswer(said, state.turn.web.pagesRead, links) }

        // One that was a made-up link alone leaves the call's own summary, its links checked too.
        val text = cited(written.text).ifEmpty { if (written.text.isEmpty()) "" else cited(summary) }

        val isLacked = isLacked(
            written.copy(text),
            state
        )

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
            // Said not to be searched only when the web was asked for them.
            state.isPrivate,
            offered.topic,
            AnswerFigures.madeUpIn(text, state),
            state.turn.web.problem
        )
    }

    /** The text of the answer, written from what the turn [found], else from all it found. */
    suspend fun written(
        state: TurnState,
        summary: String,
        report: suspend (AgentStep) -> Unit,
        found: List<Found>? = null,
        isUnchanged: Boolean = false
    ): FoundAnswer {
        // With no conclusion of its own, the last answer drafted is it: written from what was found with none, the
        // answer can deny what the held drafts named.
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

    /** What was found, as far as the context goes. */
    suspend fun fittedOf(state: TurnState): List<Found> {
        val fitted = state.budget.fit(Found.textsOf(state.found), state.dropped)
        return Found.fittedOf(fitted, state.found)
    }

    // Whether the note the task means was read: the one its words or the person settled, or the open one it points at.
    // Any other pick of the model's may be the wrong note, which the notes' own silence then tells.
    private fun isMeantRead(state: TurnState): Boolean {
        val frame = state.frame ?: return false
        val isSure = !frame.isGuessed || frame.meant == state.turn.openNote
        return isSure && frame.meant in state.turn.reads.opened
    }

    // Whether the notes lack some of what the task asks: asked of what was found before the answer is written, never
    // read from its words; where nothing was looked up, they lack what its frame found no note about.
    private fun isLacked(answer: FoundAnswer, state: TurnState): Boolean {
        if (AnswerPrompt.isNotFoundReply(answer.text)) return true

        return when (answer.held) {
            Held.ALL -> false
            Held.PART, Held.NOTHING -> true
            null -> isOfNoNote(state)
        }
    }

    // Neither a page read nor a sum worked out is the notes lacking it.
    private fun isOfNoNote(state: TurnState): Boolean =
        state.frame?.count == FrameCount.NONE &&
            state.turn.web.pagesRead
                .isEmpty() &&
            !AnswerFigures.isWorked(state)
}
