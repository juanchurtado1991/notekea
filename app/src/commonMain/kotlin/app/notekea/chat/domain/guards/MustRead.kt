package app.notekea.chat.domain.guards

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.loop.web.KeptPage
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.app.CalculateTool
import app.notekea.chat.domain.tools.app.DaysTool
import app.notekea.chat.domain.tools.app.TallyTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.RelativePath

/**
 * The notes and pages a turn must read before it answers and has not. The loop itself reads what a conclusion was drawn
 * from unread; what the task means beside what was read, the model is told to read: it picks the part it needs, where
 * whole notes read for it crowd out the rest (pool of 2026-12-22, 383 against 386). `ChatRules` says how each stands
 * with the other rules.
 */
internal object MustRead {
    /**
     * Read before the model's next call: a page the turn may read, then the note a task of the web means, the shorter
     * of the two and so the last the context drops.
     */
    fun ahead(state: TurnState): List<ToolCall> = listOfNotNull(
        pageAhead(state)?.let(::fetchOf),
        noteAhead(state)?.let(::readOf)
    )

    /**
     * A conclusion from text not read whole: the first of the unread note [call] names, the one the task means when
     * another was read in its place, and the first the search showed.
     */
    fun concludedOf(call: ToolCall, state: TurnState): Hold? {
        val canRead = state.tools[ReadTool.NAME] != null
        if (!canRead || call.name !in CONCLUDING) return null

        val (note, why) = namedOf(call, state) ?: meantOf(state) ?: searchedOf(state) ?: return null

        return Hold(
            "(Not done: ${call.name} $why. ${note.bare()} is read above, whole: work it out again from it.)",
            listOf(readOf(note))
        )
    }

    /** An answer about several notes with some unread, or about every one with some only outlined. */
    fun severalOf(state: TurnState): String? {
        val frame = state.frame ?: return null
        val reads = state.turn.reads
        val unread = frame.notes - reads.opened

        return when {
            frame.count == FrameCount.SEVERAL && unread.isNotEmpty() -> {
                "(Not done: the task means each of ${namesOf(frame.notes)}, and you have not read " +
                    "${namesOf(unread)}. Read it, then answer from all of them.)"
            }

            frame.count == FrameCount.EVERY && reads.glanced.isNotEmpty() -> {
                "(Not done: you only outlined ${namesOf(reads.glanced)}: its headings say not what it holds. Read " +
                    "each the task means, then answer.)"
            }

            else -> {
                null
            }
        }
    }

    /** An answer with notes unread on the topic of those read, that write the task's words. */
    fun topicOf(state: TurnState): String? {
        val related = state.turn.reads.related
        if (related.isEmpty()) return null
        val isOne = related.size == 1

        return "(Not done: ${namesOf(related)} ${if (isOne) "is" else "are"} about the same topic as what you read " +
            "and write the task's words, and you have not read ${if (isOne) "it" else "them"}. Read before you " +
            "answer, above all before saying the notes do not hold something.)"
    }

    // The first page the turn may read, while it has read none, once. One kept as a note is read by its clip, unless
    // that one was refused.
    private fun pageAhead(state: TurnState): String? {
        val page = WebChecks.pagesOf(state).firstOrNull() ?: return null
        val isKept = WebChecks.isClipped(state) || KeptPage.isNext(state)

        val isLeft =
            isKept ||
                state.hasMade(FetchTool.NAME) ||
                WebChecks.isOnlyNamed(state)

        return page.takeIf { !isLeft && state.told.add(Told.PAGE_AHEAD) }
    }

    // The note a task of the web means, beside a page it may read, once. Not beside a page kept whole, no part of it.
    private fun noteAhead(state: TurnState): RelativePath? {
        val note = state.frame?.meant?.takeIf { state.isWeb } ?: return null

        val isLeft =
            note in state.turn.reads.opened ||
                WebChecks.pagesOf(state).isEmpty() ||
                KeptPage.isAsked(state)

        return note.takeIf { !isLeft && state.told.add(Told.NOTE_AHEAD) }
    }

    private fun namedOf(call: ToolCall, state: TurnState): Pair<RelativePath, String>? = UnreadConclusion
        .noteOf(call, state)
        ?.let { it to "names ${it.bare()}, which you had not read" }

    // Once, as the note named is.
    private fun meantOf(state: TurnState): Pair<RelativePath, String>? = FrameChoice
        .unreadOf(state)
        ?.takeIf { state.told.add(Told.UNREAD_NAMED, it.value) }
        ?.let { it to "is not from ${it.bare()}, the note the task means, which you had not read" }

    // With nothing read, the first note the search showed, once.
    private fun searchedOf(state: TurnState): Pair<RelativePath, String>? {
        val shown = state.turn.passages
            .firstOrNull()
            ?.note

        val isFirst =
            shown != null &&
                state.turn.reads.read
                    .isEmpty() &&
                state.told.add(Told.UNREAD_SEARCHED)

        return shown
            ?.takeIf { isFirst }
            ?.let { it to "came from search results, which show only part of a note" }
    }

    private fun fetchOf(page: String): ToolCall = ToolCall(FetchTool.NAME, mapOf(FetchTool.URL to page))

    private fun readOf(note: RelativePath): ToolCall = ToolCall(ReadTool.NAME, mapOf(ReadTool.NOTE to note.bare()))

    private fun namesOf(notes: List<RelativePath>): String = notes.joinToString { it.bare() }

    // The calls that conclude from the text found: the answer, and the figures worked out from it.
    private val CONCLUDING = setOf(AnswerTool.NAME, TallyTool.NAME, DaysTool.NAME, CalculateTool.NAME)
}
