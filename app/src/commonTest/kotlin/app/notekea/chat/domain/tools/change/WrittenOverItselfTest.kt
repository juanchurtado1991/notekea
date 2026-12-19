package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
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
    fun `a note titled as another is told to take a name of its own unless asked`() = runTest {
        val said = listOf(
            Triple("Trip to Lisbon", "", "si, guárdalo"),
            Triple("Flights to Lisbon", "", "si, guárdalo"),
            Triple("Trip to Lisbon", "Travel", "si, guárdalo en Travel"),
            Triple("Trip to Lisbon", "", "make a new note called Trip to Lisbon")
        ).map { (title, folder, task) ->
            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf(
                    entry(path = "Projects/Trip to Lisbon.md"),
                    entry(path = "Books/Dune.md"),
                    entry(path = "Travel/Packing.md")
                ),
                task = task,
                openNote = null,
                newNotes = "Travel"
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

            val reply = ChangeTools.writeNote.run(call = call, context = context).forModel
            "a name of its own" in reply && "append" !in reply
        }

        assertEquals(
            expected = listOf(true, false, true, false),
            actual = said
        )
    }

    @Test
    fun `a note already there is told append takes the words as they read`() = runTest {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf(entry(path = "Projects/Garden plan.md")),
            task = "actually add it to my garden plan instead",
            openNote = null
        )

        val call = ToolCall(
            name = ChangeTools.writeNote.name,
            arguments = mapOf(
                "title" to "Garden plan",
                "notes" to "Projects/Garden plan",
                "text" to "pinch off the flower heads",
                "folder" to "Projects"
            )
        )

        val reply = ChangeTools.writeNote.run(call = call, context = context)

        assertEquals(
            expected = true,
            actual = "call append with it and the words as they will read there" in reply.forModel
        )
    }
}
