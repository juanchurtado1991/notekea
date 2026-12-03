package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.end.TurnEnd
import app.notekea.chat.domain.loop.steps.ReadFirst
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.work.AnswerTool

/**
 * An answer about to end a turn with nothing found that answers its task, while a page the turn may read is unread:
 * the loop reads the next page and the model answers again. The person approved those pages to be read, and the E2B
 * ended 51 failed web turns so after one page (2026-12-02).
 */
internal class UnansweredPages(private val turnEnd: TurnEnd) {
    /** The read the loop makes before [call]: the next unread page, when [call] answers and nothing found does. */
    suspend fun readOf(call: ToolCall, state: TurnState): ReadFirst? {
        if (call.name != AnswerTool.NAME) return null
        val fetch = state.tools[FetchTool.NAME] ?: return null
        val next = nextOf(state = state) ?: return null
        val summary = call.text(name = AnswerTool.TEXT)
        if (turnEnd.isAnswered(state = state, summary = summary)) return null
        val page = next.text(name = FetchTool.URL)

        return ReadFirst(
            call = next,
            tool = fetch,
            told = "(Not done: nothing read so far answers the task. Another page, $page, is read above: answer " +
                "from it, or say what the pages read do not hold.)"
        )
    }

    // The fetch of the first page the turn may read and has not.
    private fun nextOf(state: TurnState): ToolCall? = UnreadPage
        .pagesOf(state = state)
        .map { fetchOf(page = it) }
        .firstOrNull {
            state.tools.keyOf(it, state.turn) !in state.made
        }

    private fun fetchOf(page: String): ToolCall = ToolCall(
        name = FetchTool.NAME,
        arguments = mapOf(FetchTool.URL to page)
    )
}
