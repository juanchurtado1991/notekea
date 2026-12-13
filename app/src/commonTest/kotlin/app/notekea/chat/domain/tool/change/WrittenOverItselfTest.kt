package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 16 (batch 17b, 2026-12-12): "can u make it a proper recipe" of the café con leche note was a new note of
 * its name written from it, which failed as already there. A note written over itself is sent to rewrite_note.
 */
class WrittenOverItselfTest {
    @Test
    fun `a note over its source goes to rewrite_note, another title or folder not`() = runTest {
        val said = listOf(
            "Café con leche" to "",
            "Coffee guide" to "",
            "Café con leche" to "Drinks"
        ).map { (title, folder) ->
            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf(entry(path = "Recipes/Café con leche.md")),
                task = "the cafe con leche note is like one line, can u make it a proper recipe, in Drinks",
                openNote = null
            )

            val call = ToolCall(
                name = ChangeTools.writeNote.name,
                arguments = mapOf(
                    "title" to title,
                    "notes" to "Recipes/Café con leche",
                    "text" to "a proper recipe",
                    "folder" to folder
                )
            )

            val reply = ChangeTools.writeNote.run(call = call, context = context)
            "rewrite_note" in reply.forModel
        }

        assertEquals(
            expected = listOf(true, false, false),
            actual = said
        )
    }

    @Test
    fun `a new note with no folder titled as any note goes to rewrite_note`() = runTest {
        val said = listOf(
            "Trip to Lisbon" to "",
            "Flights to Lisbon" to "",
            "Trip to Lisbon" to "Travel"
        ).map { (title, folder) ->
            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf(
                    entry(path = "Projects/Trip to Lisbon.md"),
                    entry(path = "Books/Dune.md")
                ),
                task = "si, guárdalo en Travel",
                openNote = null
            )

            val call = ToolCall(
                name = ChangeTools.writeNote.name,
                arguments = mapOf(
                    "title" to title,
                    "notes" to "Books/Dune",
                    "text" to "the flight prices found",
                    "folder" to folder
                )
            )

            val reply = ChangeTools.writeNote.run(call = call, context = context)
            "rewrite_note" in reply.forModel
        }

        assertEquals(
            expected = listOf(true, false, false),
            actual = said
        )
    }
}
