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
        1,
        "busca en internet cómo cultivar tomates en macetas",
        ChatScope.VAULT,
        ChatStep.WRITING,
        "",
        emptyList(),
        null,
        null,
        null
    )

    @Test
    fun `the offer stands on the answer from pages, not reloaded, and goes once answered`() {
        val page = ReadPage("https://example.org/tomates", "Tomates en macetas")

        val answered = asked.after(
            AgentStep.Finished("Usa macetas grandes.", pages = listOf(page))
        )

        var closed = answered

        EntryFeedback.on(
            ChatIntent.OnWebSaveClose(1),
            { _, change -> closed = change(closed) },
            {}
        )

        val reloaded = ChatEntry.of(
            answered.toTurn(),
            1
        )

        assertEquals(
            listOf(true, false, false),
            listOf(answered.isSaveOffered, closed.isSaveOffered, reloaded.isSaveOffered)
        )
    }
}
