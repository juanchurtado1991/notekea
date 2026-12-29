package app.notekea.chat.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.conversation.ProposalOutcome
import app.notekea.chat.domain.conversation.ProposedChange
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
            "A serializer.",
            emptyList(),
            listOf(ReadPage("https://ghost.dev", "Ghost"))
        )

        assertEquals(
            said,
            TurnItemMappers.toDomain(TurnItemMappers.toDto(said))
        )
    }

    @Test
    fun `whose text a change wrote and the pages it was written from are kept with it`() {
        val change = ProposedChange(
            ActionKind.WRITE_FROM_NOTES,
            emptyList(),
            "# Ghost",
            "Ghost",
            pages = listOf("https://ghost.dev"),
            isGiven = true
        )

        val proposed = TurnItem.Proposal(listOf(change), ProposalOutcome.DONE, null, true)

        assertEquals(
            proposed,
            TurnItemMappers.toDomain(TurnItemMappers.toDto(proposed))
        )
    }
}
