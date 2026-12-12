package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The note asked to change, written as a new one of its title: "make the café con leche note a proper recipe" was
 * proposed as a new `Recipes/Café con leche.md`, which failed on Do it (held-out 16 and 20, 2026-12-11). Only a note
 * whose path is taken is refused: beside its sources, in the folder asked for, or at the root.
 */
class NoteTakenTest {
    private val notes = listOf(
        "Recipes/Café con leche.md",
        "Drinks/Iced tea.md",
        "Journal/Monday.md",
        "Home.md"
    )

    private fun contextOf(task: String) = ToolContext(
        vaultPath = VAULT,
        notes = notes.map { entry(path = it) },
        task = task,
        openNote = null
    )

    private suspend fun written(
        title: String,
        sources: String,
        context: ToolContext,
        folder: String? = null
    ): String {
        val placed = folder?.let { mapOf("folder" to it) }.orEmpty()

        val call = ToolCall(
            name = ChangeTools.writeNote.name,
            arguments = placed + mapOf(
                "title" to title,
                "notes" to sources,
                "text" to "A proper recipe: ingredients and steps."
            )
        )

        return ChangeTools.writeNote.run(call = call, context = context).forModel
    }

    @Test
    fun `a note written where one of its title is, beside its sources, in the folder asked or at the root, is refused`() =
        runTest {
            val context =
                contextOf(task = "make the cafe con leche note a proper recipe, in Drinks the iced tea")

            val results = listOf(
                written(
                    title = "Café con leche",
                    sources = "Recipes/Café con leche",
                    context = context
                ),
                written(title = "monday", sources = "Journal/Monday", context = context),
                written(
                    title = "Iced tea",
                    sources = "Recipes/Café con leche",
                    context = context,
                    folder = "Drinks"
                ),
                written(
                    title = "Home",
                    sources = "Recipes/Café con leche\nJournal/Monday",
                    context = context
                )
            )

            assertEquals(
                expected = listOf(true, true, true, true, 0),
                actual = results.map {
                    " is already there" in it && ChangeTools.rewriteNote.name in it
                } + context.work.changes.size
            )
        }

    @Test
    fun `a note of a title another folder holds, written where none is, is added`() = runTest {
        val context =
            contextOf(task = "write the café con leche recipe in Drinks, and a note Iced tea")

        val results = listOf(
            written(
                title = "Café con leche",
                sources = "Recipes/Café con leche",
                context = context,
                folder = "Drinks"
            ),
            written(
                title = "Iced tea",
                sources = "Recipes/Café con leche\nJournal/Monday",
                context = context
            )
        )

        assertEquals(
            expected = listOf(true, true, 2),
            actual = results.map {
                it.startsWith(prefix = "write_note: added")
            } + context.work.changes.size
        )
    }
}
