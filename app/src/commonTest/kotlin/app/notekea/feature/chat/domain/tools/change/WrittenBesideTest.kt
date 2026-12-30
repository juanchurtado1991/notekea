package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class WrittenBesideTest {
    private val context = ToolContext(
        VAULT,
        listOf("Recipes/Arepas.md", "Recipes/Tacos.md", "Recipes/Summary.md").map {
            entry(it)
        },
        TurnTask("write a note Summary of my arepas and tacos recipes"),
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

        assertEquals("write_note: not added", said.forModel.substringBefore("."))
    }
}
