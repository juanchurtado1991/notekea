package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.guards.WebChecks
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.turn.TurnState

/**
 * A page the turn may read and has not read: the loop reads the first one itself, before the model's next call. Told
 * to read the page, a small model still answered or wrote its note from the search's lines (the E2B, 28 of its failed
 * web tasks read no page, 2026-12-02); and choosing to read is one thing less the model does in a turn of the web.
 */
internal object UnreadPage {
    /** The pages the turn may read: those the task writes, then the trusted ones its searches found. */
    fun pagesOf(state: TurnState): List<String> =
        (WebAsked.pagesOf(task = state.task) + state.turn.web.readable).distinct()

    /** Whether the turn read a page already. */
    fun isRead(state: TurnState): Boolean = state.made.any {
        it.startsWith(prefix = "${FetchTool.NAME}:")
    }

    /**
     * The page the loop reads now: the first the turn may read, while it has read none; told once. A page the request
     * asks to keep as a note is not read: the clip reads it ([KeptPage]).
     */
    fun pageOf(state: TurnState): String? {
        val page = pagesOf(state = state).firstOrNull() ?: return null
        val isKept = WebChecks.isClipped(state = state) || KeptPage.isAsked(state = state)

        val isLeft =
            isKept ||
                isRead(state = state) ||
                WebChecks.isOnlyNamed(state = state)

        if (isLeft) return null
        val isFirst = state.told.add(element = UNREAD)
        return page.takeIf { isFirst }
    }

    private const val UNREAD = "page unread"
}
