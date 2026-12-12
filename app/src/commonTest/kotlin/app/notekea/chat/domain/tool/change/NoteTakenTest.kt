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
    private fun contextOf(
        task: String = "the cafe con leche note is one line, make it a proper recipe"
    ) = ToolContext(
        vaultPath = VAULT,
        notes = listOf("Recipes/Café con leche.md", "Drinks/Iced tea.md", "Journal/Monday.md").map {
            entry(path = it)
        },
        task = task,
        openNote = null
    )

    private suspend fun written(
        title: String,
        sources: String,
        folder: String? = null,
        context: ToolContext
    ): String {
        val placed = folder?.let { mapOf("folder" to it) }.orEmpty()

        return ChangeTools.writeNote.run(
            call = ToolCall(
                name = ChangeTools.writeNote.name,
                arguments = placed + mapOf(
                    "title" to title,
                    "notes" to sources,
                    "text" to "A proper recipe: ingredients and steps."
                )
            ),
            context = context
        ).forModel
    }

    @Test
    fun `a note written beside its sources or in the folder asked, where one of its title is, is refused`() =
        runTest {
            val context = contextOf()

            val results = listOf(
                written(title = "Café con leche", sources = "Recipes/Café con leche", context = context),
                written(title = "monday", sources = "Journal/Monday", context = context)
            )

            assertEquals(
                expected = listOf(true, true, 0),
                actual = results.map {
                    " is already there" in it && ChangeTools.rewriteNote.name in it
                } + context.work.changes.size
            )
        }

    @Test
    fun `a note of a title another folder holds, written where none is, is added`() = runTest {
        val context = contextOf(task = "write the café con leche recipe in Drinks, and a note Iced tea")

        val results = listOf(
            written(
                title = "Café con leche",
                sources = "Recipes/Café con leche",
                folder = "Drinks",
                context = context
            ),
            written(title = "Iced tea", sources = "Recipes/Café con leche\nJournal/Monday", context = context)
        )

        assertEquals(
            expected = listOf(true, true, 2),
            actual = results.map { it.startsWith(prefix = "write_note: added") } + context.work.changes.size
        )
    }
}
