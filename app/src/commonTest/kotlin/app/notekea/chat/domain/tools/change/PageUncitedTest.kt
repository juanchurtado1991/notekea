package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A text added in a turn that read a page says which page it is from, or that it is from none. */
class PageUncitedTest {
    private val page = ReadPage("https://monastery.example.pt/hours", "Open from 09:30 to 17:30.")

    // What each append of [texts] is told, in one turn that read [pages].
    private suspend fun told(pages: List<ReadPage>, vararg texts: String): List<Boolean> {
        val context = ToolContext(
            VAULT,
            listOf(entry("Trips/Lisbon.md")),
            TurnTask("add the monastery's hours to Trips/Lisbon"),
            null
        )

        pages.forEach { context.web.keep(it) }

        return texts.map { text ->
            val reply = replyOf(
                ChangeTools.append,
                context,
                ActionField.NOTE.written to "Trips/Lisbon",
                ActionField.TEXT.written to text
            )

            reply.startsWith("append: added")
        }
    }

    @Test
    fun `a text with no page is held once, a cited one and a turn with no page read are not`() = runTest {
        val text = "Open from 09:30 to 17:30."

        assertEquals(
            listOf(listOf(false, true), listOf(true), listOf(true), listOf(true)),
            listOf(
                told(listOf(page), text, text),
                told(listOf(page), "$text [@1]"),
                told(listOf(page), "$text ${page.link}"),
                told(emptyList(), text)
            )
        )
    }
}
