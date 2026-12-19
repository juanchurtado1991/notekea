package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.turn.TurnState

/**
 * What the loop reads itself before the model's next call, made as the model's own calls: a page the turn may read
 * and has not ([UnreadPage]), then the note a task of the web means ([UnreadMeant]), the shorter of the two and so
 * the last the context drops.
 */
internal object ReadAhead {
    fun callsOf(state: TurnState): List<ToolCall> {
        val page = UnreadPage.pageOf(state = state)
        val note = UnreadMeant.noteOf(state = state)?.bare()
        val fetch = page?.let(::fetchOf)
        val read = note?.let(::readOf)
        return listOfNotNull(fetch, read)
    }

    private fun fetchOf(page: String): ToolCall = ToolCall(
        name = FetchTool.NAME,
        arguments = mapOf(FetchTool.URL to page)
    )

    private fun readOf(note: String): ToolCall = ToolCall(
        name = ReadTool.NAME,
        arguments = mapOf(ReadTool.NOTE to note)
    )
}
