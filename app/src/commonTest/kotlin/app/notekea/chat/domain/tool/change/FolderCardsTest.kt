package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The code review of PR B: a folder's cards were swapped for the open note's when the task did not write the folder
 * as the model named it, and make_cards with neither a note nor a folder took the open note.
 */
class FolderCardsTest {
    private val notes = listOf(entry(path = "Desserts/Flan.md"), entry(path = "Recipes/Arepas.md"))

    private suspend fun said(task: String, arguments: Map<String, String>): String = ChangeTools
        .makeCards
        .run(
            call = ToolCall(name = ChangeTools.makeCards.name, arguments = arguments),
            context = ToolContext(
                vaultPath = VAULT,
                notes = notes,
                task = task,
                openNote = RelativePath(value = "Recipes/Arepas.md")
            )
        )
        .forModel

    @Test
    fun `a folder the task writes otherwise is kept, never the open note`() = runTest {
        val folder = mapOf("folder" to "Desserts")
        val said = said(task = "make cards of my dessert notes", arguments = folder)
        val found = listOf("make_cards, Desserts" in said, "Arepas" in said)
        val expected = listOf(true, false)
        assertEquals(expected = expected, actual = found)
    }

    @Test
    fun `cards of no note nor folder are asked for one`() = runTest {
        val said = said(task = "make study cards", arguments = emptyMap())
        val isAsked = "make_cards needs the note" in said
        assertEquals(expected = true, actual = isAsked)
    }
}
