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
        vaultPath = VAULT,
        notes = listOf("Recipes/Arepas.md", "Recipes/Tacos.md", "Recipes/Summary.md").map {
            entry(path = it)
        },
        task = "write a note Summary of my arepas and tacos recipes",
        openNote = null
    )

    @Test
    fun `a note written beside its sources, where one of its name is, is refused before the card`() =
        runTest {
            val said = ChangeTools.writeNote.run(
                call = ToolCall(
                    name = ChangeTools.writeNote.name,
                    arguments = mapOf(
                        "title" to "Summary",
                        "notes" to "Recipes/Arepas\nRecipes/Tacos",
                        "text" to "What the two recipes need."
                    )
                ),
                context = context
            )

            assertEquals(
                expected = "write_note: not added",
                actual = said.forModel.substringBefore(delimiter = ".")
            )
        }
}
