package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note written over itself is sent to rewrite_note. */
class WrittenOverItselfTest {
    @Test
    fun `a note over its source goes to rewrite_note, another title or folder not`() = runTest {
        val said = listOf(
            "Café con leche" to "",
            "Coffee guide" to "",
            "Café con leche" to "Drinks"
        ).map { (title, folder) ->
            val context = ToolContext(
                VAULT,
                listOf(entry("Recipes/Café con leche.md")),
                TurnTask("the cafe con leche note is like one line, can u make it a proper recipe, in Drinks"),
                null
            )

            val call = ToolCall(
                ChangeTools.writeNote.name,
                mapOf(
                    "title" to title,
                    "notes" to "Recipes/Café con leche",
                    "text" to "a proper recipe",
                    "folder" to folder
                )
            )

            val reply = ChangeTools.writeNote.run(call, context)
            "rewrite_note" in reply.forModel
        }

        assertEquals(
            listOf(true, false, false),
            said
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
                VAULT,
                listOf(
                    entry("Projects/Trip to Lisbon.md"),
                    entry("Books/Dune.md"),
                    entry("Travel/Packing.md")
                ),
                TurnTask(task),
                null,
                newNotes = "Travel"
            )

            val call = ToolCall(
                ChangeTools.writeNote.name,
                mapOf(
                    "title" to title,
                    "notes" to "Books/Dune",
                    "text" to "the flight prices found",
                    "folder" to folder
                )
            )

            val reply = ChangeTools.writeNote.run(call, context).forModel
            "a name of its own" in reply && "append" !in reply
        }

        assertEquals(
            listOf(true, false, true, false),
            said
        )
    }

    @Test
    fun `a note already there is told append takes the words as they read`() = runTest {
        val context = ToolContext(
            VAULT,
            listOf(entry("Projects/Garden plan.md")),
            TurnTask("actually add it to my garden plan instead"),
            null
        )

        val call = ToolCall(
            ChangeTools.writeNote.name,
            mapOf(
                "title" to "Garden plan",
                "notes" to "Projects/Garden plan",
                "text" to "pinch off the flower heads",
                "folder" to "Projects"
            )
        )

        val reply = ChangeTools.writeNote.run(call, context)

        assertEquals(
            true,
            "call append with it and the words as they will read there" in reply.forModel
        )
    }

    // Told how to write in the other note, the model added the new note's headings to it, which nobody asked.
    @Test
    fun `a new note named as another one is told to take another title, never how to write in that one`() = runTest {
        val context = ToolContext(
            VAULT,
            listOf(entry("Meetings/Vendor call.md")),
            TurnTask("make a note in Meetings for my call with Marta"),
            null
        )

        val call = ToolCall(ChangeTools.createNote.name, mapOf("title" to "Vendor call", "folder" to "Meetings"))
        val reply = ChangeTools.createNote.run(call, context).forModel

        assertEquals(
            listOf(true, false),
            listOf("call create_note with another title" in reply, "as they will read" in reply)
        )
    }

    // Added the second time, the card failed at Do it, as a new note cannot take the place of one there.
    @Test
    fun `a note where its own source is stays refused when written again, its source named with its folder or not`() =
        runTest {
            val said = listOf("Recipes/Café con leche", "Café con leche").map { source ->
                val context = ToolContext(
                    VAULT,
                    listOf(entry("Recipes/Café con leche.md")),
                    TurnTask("make the café con leche note a proper recipe"),
                    null
                )

                val call = ToolCall(
                    ChangeTools.writeNote.name,
                    mapOf("title" to "Café con leche", "notes" to source, "text" to "a proper recipe")
                )

                List(2) {
                    ChangeTools.writeNote
                        .run(call, context)
                        .forModel
                        .substringBefore(".")
                }.last()
            }

            assertEquals(listOf("write_note: not added", "write_note: not added"), said)
        }
}
