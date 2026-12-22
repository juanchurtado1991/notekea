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
 * The notes and pages a turn must read before it answers and has not: each case says which and when, and the loop
 * reads them itself, as the model's own calls. Told to read, a small model still answers unread. `ChatRules` says how
 * each stands with the other rules.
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

    /** A conclusion from text not read whole: the unread note [call] names, else the first the search showed. */
    fun concludedOf(call: ToolCall, state: TurnState): Hold? {
        val canRead = state.tools[ReadTool.NAME] != null
        if (!canRead || call.name !in CONCLUDING) return null

        val named = UnreadConclusion.noteOf(call, state)
        val note = named ?: searchedOf(state) ?: return null

        val why = if (named != null) {
            "names ${note.bare()}, which you had not read"
        } else {
            "came from search results, which show only part of a note"
        }

        return Hold(
            "(Not done: ${call.name} $why. ${note.bare()} is read above, whole: work it out again from it.)",
            listOf(readOf(note))
        )
    }

    /**
     * An answer with nothing found that answers its task, while a page the turn may read is unread. The person approved
     * those pages, and a small model gives up after one.
     */
    suspend fun pageOf(
        call: ToolCall,
        state: TurnState,
        isAnswered: suspend (state: TurnState, summary: String) -> Boolean
    ): Hold? {
        if (state.tools[FetchTool.NAME] == null) return null
        val next = nextPageOf(state) ?: return null
        if (isAnswered(state, call.text(AnswerTool.TEXT))) return null

        return Hold(
            "(Not done: nothing read so far answers the task. Another page, ${next.text(FetchTool.URL)}, is read " +
                "above: answer from it, or say what the pages read do not hold.)",
            listOf(next)
        )
    }

    /** An answer with the one note the task means unread and another read. */
    fun meantOf(state: TurnState): Hold? {
        val meant = FrameChoice.unreadOf(state) ?: return null

        return Hold(
            "(Not done: the task means ${meant.bare()}, and you had not read it. It is read above: answer from it.)",
            listOf(readOf(meant))
        )
    }

    /** An answer about several notes with some unread, or about every one with some only outlined. */
    fun severalOf(state: TurnState): Hold? {
        val frame = state.frame ?: return null
        val reads = state.turn.reads
        val unread = frame.notes - reads.opened

        return when {
            frame.count == FrameCount.SEVERAL && unread.isNotEmpty() -> holdOf(
                "the task means each of ${namesOf(frame.notes)}, and",
                unread,
                "answer from all of them"
            )

            // Not read by the loop: which of the outlined the task means is the model's to say.
            frame.count == FrameCount.EVERY && reads.glanced.isNotEmpty() -> Hold(
                "(Not done: you only outlined ${namesOf(reads.glanced)}: its headings say not what it holds. Read " +
                    "each the task means, then answer.)"
            )

            else -> null
        }
    }

    /** An answer with notes unread on the topic of those read, that write the task's words. */
    fun topicOf(state: TurnState): Hold? {
        // A namesake the answer must leave out is not read for it.
        val related = state.turn.reads.related - FrameChoice.namesakesOf(state).toSet()
        if (related.isEmpty()) return null

        return holdOf(
            "about the same topic as what you read, and writing the task's words,",
            related,
            "answer from all you read, above all before saying the notes do not hold something"
        )
    }

    // The [unread] notes read, and what is told of them: above only those the loop had room for.
    private fun holdOf(why: String, unread: List<RelativePath>, then: String): Hold {
        fun told(above: String) = "(Not done: $why you had not read ${namesOf(unread)}. $above$then.)"

        return Hold(
            told("${isOf(unread)} read above: "),
            unread.map(::readOf),
            toldShort = { made ->
                val left = unread.drop(made)
                told("Only ${namesOf(unread.take(made))} fit above. Read ${namesOf(left)} too, still unread, then ")
            }
        )
    }

    // The first page the turn may read, while it has read none, once. One kept as a note is read by its clip.
    private fun pageAhead(state: TurnState): String? {
        val page = WebChecks.pagesOf(state).firstOrNull() ?: return null
        val isKept = WebChecks.isClipped(state) || KeptPage.isAsked(state)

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

    // With nothing read, the first note the search showed, once.
    private fun searchedOf(state: TurnState): RelativePath? {
        val shown = state.turn.passages
            .firstOrNull()
            ?.note

        val isFirst =
            shown != null &&
                state.turn.reads.read
                    .isEmpty() &&
                state.told.add(Told.UNREAD_SEARCHED)

        return shown?.takeIf { isFirst }
    }

    // The fetch of the first page the turn may read and has not fetched: one read beside another already, or one
    // still in the turn's reads, so the model is never told of a page read above that the fetch refused.
    private suspend fun nextPageOf(state: TurnState): ToolCall? {
        val web = state.turn.web

        return WebChecks
            .pagesOf(state)
            .filter { web.hasRead(it) || web.canRead }
            .map(::fetchOf)
            .firstOrNull { state.tools.keyOf(it, state.turn) !in state.made }
    }

    private fun fetchOf(page: String): ToolCall = ToolCall(FetchTool.NAME, mapOf(FetchTool.URL to page))

    private fun readOf(note: RelativePath): ToolCall = ToolCall(ReadTool.NAME, mapOf(ReadTool.NOTE to note.bare()))

    private fun namesOf(notes: List<RelativePath>): String = notes.joinToString { it.bare() }

    private fun isOf(notes: List<RelativePath>): String = if (notes.size == 1) "It is" else "They are"

    // The calls that conclude from the text found: the answer, and the figures worked out from it.
    private val CONCLUDING = setOf(AnswerTool.NAME, TallyTool.NAME, DaysTool.NAME, CalculateTool.NAME)
}
