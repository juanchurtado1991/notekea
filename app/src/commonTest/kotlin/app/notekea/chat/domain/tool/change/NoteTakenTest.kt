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
 * proposed as a new `Recipes/Café con leche.md`, which failed on Do it (held-out 16 and 20, 2026-12-11).
 */
class NoteTakenTest {
    private fun contextOf(task: String) = ToolContext(
        vaultPath = VAULT,
        notes = listOf("Recipes/Café con leche.md", "Drinks/Iced tea.md").map { entry(path = it) },
        task = task,
        openNote = null
    )

    private suspend fun written(title: String, folder: String?, context: ToolContext): String {
        val placed = folder?.let { mapOf("folder" to it) }.orEmpty()

        return ChangeTools.writeNote.run(
            call = ToolCall(
                name = ChangeTools.writeNote.name,
                arguments = placed + mapOf(
                    "title" to title,
                    "notes" to "Recipes/Café con leche",
                    "text" to "A proper recipe: ingredients and steps."
                )
            ),
            context = context
        ).forModel
    }

    @Test
    fun `a note titled as one of its folder, or of none, is refused and told to rewrite or append`() = runTest {
        val context = contextOf(task = "the cafe con leche note is one line, make it a proper recipe")

        val results = listOf(
            written(title = "Café con leche", folder = "Recipes", context = context),
            written(title = "café con leche", folder = null, context = context),
            written(title = "Recipes/Café con leche", folder = null, context = context)
        )

        assertEquals(
            expected = List(size = 3) { true } + 0,
            actual = results.map {
                it.startsWith(prefix = "write_note: not added. Recipes/Café con leche is a note") &&
                    ChangeTools.rewriteNote.name in it
            } + context.work.changes.size
        )
    }

    @Test
    fun `a note of that title in another folder, or of a title of its own, is added`() = runTest {
        val context = contextOf(task = "write a café con leche note in Drinks and a coffee guide")

        val results = listOf(
            written(title = "Café con leche", folder = "Drinks", context = context),
            written(title = "Coffee guide", folder = null, context = context)
        )

        assertEquals(
            expected = listOf(true, true, 2),
            actual = results.map { it.startsWith(prefix = "write_note: added") } + context.work.changes.size
        )
    }
}
