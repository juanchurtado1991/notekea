package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A note write_note writes goes beside the notes it is written from: one of its name already there is refused before
 * the card, not at Do it after the card's earlier steps were done (the review of 2026-12-19, T6).
 */
class WrittenBesideTest {
    private val context = ToolContext(
        VAULT,
        listOf("Recipes/Arepas.md", "Recipes/Tacos.md", "Recipes/Summary.md").map {
            entry(it)
        },
        "write a note Summary of my arepas and tacos recipes",
        null
    )

    @Test
    fun `a note written beside its sources, where one of its name is, is refused before the card`() = runTest {
        val said = ChangeTools.writeNote.run(
            ToolCall(
                ChangeTools.writeNote.name,
                mapOf(
                    "title" to "Summary",
                    "notes" to "Recipes/Arepas\nRecipes/Tacos",
                    "text" to "What the two recipes need."
                )
            ),
            context
        )

        assertEquals(
            "write_note: not added",
            said.forModel.substringBefore(".")
        )
    }
}
