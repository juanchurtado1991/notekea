package app.notekea.chat.domain.guards

import app.notekea.chat.domain.loop.ReadFirst
import app.notekea.chat.domain.loop.web.UnreadPage
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.TurnState

/**
 * An answer about to end a turn with nothing found that answers its task, while a page the turn may read is unread:
 * the loop reads the next page and the model answers again. The person approved those pages to be read, and the E2B
 * ended 51 failed web turns so after one page (2026-12-02).
 */
internal class UnansweredPages(
    private val isAnswered: suspend (state: TurnState, summary: String) -> Boolean
) : ReadsFirst {
    /** The read the loop makes before [call]: the next unread page, when [call] answers and nothing found does. */
    override suspend fun readOf(call: ToolCall, state: TurnState): ReadFirst? {
        if (call.name != AnswerTool.NAME) return null
        val fetch = state.tools[FetchTool.NAME] ?: return null
        val next = nextOf(state = state) ?: return null
        val summary = call.text(name = AnswerTool.TEXT)
        if (isAnswered(state, summary)) return null
        val page = next.text(name = FetchTool.URL)

        return ReadFirst(
            call = next,
            tool = fetch,
            told = "(Not done: nothing read so far answers the task. Another page, $page, is read above: answer " +
                "from it, or say what the pages read do not hold.)"
        )
    }

    // The fetch of the first page the turn may read and has not fetched: one read beside another already, or one
    // still in the turn's reads (the code review of 2026-12-03: past the eighth, the model was told of a page read
    // above that the fetch had refused).
    private suspend fun nextOf(state: TurnState): ToolCall? {
        val web = state.turn.web

        return UnreadPage
            .pagesOf(state = state)
            .filter { page ->
                web.hasRead(url = page) || web.canRead
            }
            .map { fetchOf(page = it) }
            .firstOrNull {
                state.tools.keyOf(it, state.turn) !in state.made
            }
    }

    private fun fetchOf(page: String): ToolCall = ToolCall(
        name = FetchTool.NAME,
        arguments = mapOf(FetchTool.URL to page)
    )
}
