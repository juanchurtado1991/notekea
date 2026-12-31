package app.notekea.feature.chat.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.conversation.ProposalOutcome
import app.notekea.feature.chat.domain.conversation.ProposedChange
import app.notekea.feature.chat.domain.conversation.TurnItem
import app.notekea.feature.chat.domain.writing.ReadPage
import kotlin.test.Test
import kotlin.test.assertEquals

class TurnItemMappersTest {
    @Test
    fun `the web pages an answer read are kept with it, by address and title`() {
        val said = TurnItem.Text(
            "A serializer.",
            emptyList(),
            listOf(ReadPage("https://ghost.dev", "Ghost"))
        )

        assertEquals(said, TurnItemMappers.toDomain(TurnItemMappers.toStored(said)))
    }

    @Test
    fun `what is told under an answer is kept with it, and whether it is beside a change`() {
        val said = TurnItem.Text(
            "Es kostet 470.",
            emptyList(),
            unbacked = listOf("470"),
            webProblem = WebSearchProblem.OFFLINE,
            isBeside = true,
            assumed = listOf("1.250 = 1250"),
            isCut = true,
            readInPart = listOf("Umbau")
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

        assertEquals(proposed, TurnItemMappers.toDomain(TurnItemMappers.toStored(proposed)))
    }
}
