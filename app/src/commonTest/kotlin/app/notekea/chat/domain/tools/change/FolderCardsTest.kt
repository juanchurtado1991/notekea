package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The code review of PR B and the Mac's probe: a folder the task does not write is asked about, never swapped for the
 * open note; beside a note it is left out (the E4B's cards of a new note "in Biologia").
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
    fun `a folder the task does not write is asked about, never the open note's cards`() = runTest {
        val folder = mapOf("folder" to "Desserts")
        val said = said(task = "make cards of my dessert notes", arguments = folder)
        val found = listOf("Ask the person" in said, "Arepas" in said)
        val expected = listOf(true, false)
        assertEquals(expected = expected, actual = found)
    }

    @Test
    fun `beside a note, a folder the task does not write is left out`() = runTest {
        val beside = mapOf("note" to "Arepas", "folder" to "Desserts")
        val said = said(task = "make study cards of Arepas", arguments = beside)
        val found = listOf("- make_cards, Arepas" in said, "of the note named alone" in said)
        val expected = listOf(true, true)
        assertEquals(expected = expected, actual = found)
    }

    @Test
    fun `beside a note, a folder only the pasted text writes is left out`() = runTest {
        val task = "Crea una nota del archivo adjunto, con sus tarjetas de estudio\n\n" +
            "Guía de arepas\nLa masa lleva agua."

        val beside = mapOf("note" to "Arepas", "folder" to "Guía de arepas")
        val said = said(task = task, arguments = beside)
        val found = listOf("- make_cards, Arepas" in said, "of the note named alone" in said)
        val expected = listOf(true, true)
        assertEquals(expected = expected, actual = found)
    }

    @Test
    fun `cards of no note nor folder are asked for one`() = runTest {
        val said = said(task = "make study cards", arguments = emptyMap())
        val isAsked = "make_cards needs the note" in said
        assertEquals(expected = true, actual = isAsked)
    }
}
