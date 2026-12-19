package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.EntryFeedback
import app.notekea.chat.presentation.viewmodel.after
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Keeping what the web said is offered on the answer that read the pages: not again on the same answer reloaded from
 * the history, and not after it was answered (review: it came back after a scroll and on old turns).
 */
class WebSaveOfferTest {
    private val asked = ChatEntry(
        id = 1,
        question = "busca en internet cómo cultivar tomates en macetas",
        scope = ChatScope.VAULT,
        step = ChatStep.WRITING,
        answer = "",
        sources = emptyList(),
        scopeName = null,
        outcome = null,
        error = null
    )

    @Test
    fun `the offer stands on the answer from pages, not reloaded, and goes once answered`() {
        val page = ReadPage(address = "https://example.org/tomates", text = "Tomates en macetas")

        val answered = asked.after(
            step = AgentStep.Finished(summary = "Usa macetas grandes.", pages = listOf(page))
        )

        var closed = answered

        EntryFeedback.on(
            intent = ChatIntent.OnWebSaveClose(id = 1),
            update = { _, change -> closed = change(closed) },
            keep = {}
        )

        val reloaded = ChatEntry.of(
            turn = answered.toTurn(),
            id = 1
        )

        assertEquals(
            expected = listOf(true, false, false),
            actual = listOf(answered.isSaveOffered, closed.isSaveOffered, reloaded.isSaveOffered)
        )
    }
}
