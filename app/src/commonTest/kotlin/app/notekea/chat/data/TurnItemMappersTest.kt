package app.notekea.chat.data

import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.writing.ReadPage
import kotlin.test.Test
import kotlin.test.assertEquals

/** What an answer said, kept in the chat's history and read back. */
class TurnItemMappersTest {
    // The developer, 2026-12-07: the web pages an answer read are shown apart from its notes, in a past chat too.
    @Test
    fun `the web pages an answer read are kept with it, by address and title`() {
        val said = TurnItem.Text(
            text = "A serializer.",
            sources = emptyList(),
            pages = listOf(ReadPage(address = "https://ghost.dev", text = "Ghost"))
        )

        assertEquals(
            expected = said,
            actual = TurnItemMappers.toDomain(dto = TurnItemMappers.toDto(item = said))
        )
    }
}
