package app.notekea.chat.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.conversation.ProposalOutcome
import app.notekea.chat.domain.conversation.ProposedChange
import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.WebSearchProblem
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
            TurnItemMappers.toDomain(TurnItemMappers.toStored(said))
        )
    }

    // The review of 2026-12-28: a figure marked as backed by nothing stood as a fact once the app was opened again.
    @Test
    fun `what is told under an answer is kept with it, and whether it is beside a change`() {
        val said = TurnItem.Text(
            "Es kostet 470.",
            emptyList(),
            unbacked = listOf("470"),
            webProblem = WebSearchProblem.OFFLINE,
            isBeside = true,
            assumed = listOf("1.250 = 1250")
        )

        assertEquals(said, TurnItemMappers.toDomain(TurnItemMappers.toStored(said)))
    }

    @Test
    fun `whose text a change wrote, its pages and the file it made are kept with it`() {
        val change = ProposedChange(
            ActionKind.WRITE_FROM_NOTES,
            emptyList(),
            "# Ghost",
            "Ghost",
            pages = listOf("https://ghost.dev"),
            isGiven = true,
            made = listOf(RelativePath("Web/Ghost.md"))
        )

        val proposed = TurnItem.Proposal(listOf(change), ProposalOutcome.DONE, null)

        assertEquals(
            proposed,
            TurnItemMappers.toDomain(TurnItemMappers.toStored(proposed))
        )
    }
}
