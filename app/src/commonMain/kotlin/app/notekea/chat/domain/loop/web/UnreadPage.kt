package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.steps.ReadFirst
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.work.AnswerTool

/**
 * A conclusion drawn from the web's search results alone, which show a line of each page. Told to read the page, a
 * small model still wrote from those lines (the E2B, 28 of its failed web tasks: no page read, 2026-12-02); so the
 * loop reads the first page the turn may read, once, and the model works it out again, as for a note unread.
 */
internal object UnreadPage {
    /** The pages the turn may read: those the task writes, then the trusted ones its searches found. */
    fun pagesOf(state: TurnState): List<String> =
        (WebAsked.pagesOf(task = state.task) + state.turn.web.readable).distinct()

    /** Whether the turn read a page already. */
    fun isRead(state: TurnState): Boolean = state.made.any {
        it.startsWith(prefix = "${FetchTool.NAME}:")
    }

    /** The page the loop reads before [call], which concludes with none read; null when there is nothing to read. */
    fun readOf(call: ToolCall, state: TurnState): ReadFirst? {
        if (call.name !in CONCLUDING) return null
        val fetch = state.tools[FetchTool.NAME] ?: return null
        val page = pagesOf(state = state).firstOrNull() ?: return null
        val isKept = isRead(state = state) || WebChecks.isClipped(state = state)
        if (isKept) return null
        val isFirst = state.told.add(element = UNREAD)
        if (!isFirst) return null

        return ReadFirst(
            call = ToolCall(
                name = FetchTool.NAME,
                arguments = mapOf(FetchTool.URL to page)
            ),
            tool = fetch,
            told = "(Not done: ${call.name} was made with no page read, and a search's results show only a line of " +
                "each. $page is fetched above: work it out again from what it says.)"
        )
    }

    // The calls that conclude from what the web gave: the answer, and the text written into a note.
    private val CONCLUDING =
        setOf(AnswerTool.NAME, ChangeTools.writeNote.name, ChangeTools.append.name)

    private const val UNREAD = "page unread"
}
