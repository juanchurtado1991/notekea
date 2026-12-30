package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class FolderCardsTest {
    private val notes = listOf(entry("Desserts/Flan.md"), entry("Recipes/Arepas.md"))

    private suspend fun said(task: String, arguments: Map<String, String>): String = replyOf(
        ChangeTools.makeCards,
        ToolContext(
            VAULT,
            notes,
            TurnTask(task),
            RelativePath("Recipes/Arepas.md")
        ),
        arguments
    )

    @Test
    fun `a folder the task does not write is asked about, never the open note's cards`() = runTest {
        val folder = mapOf("folder" to "Desserts")
        val said = said("make cards of my dessert notes", folder)
        val found = listOf("Ask the person" in said, "Arepas" in said)
        val expected = listOf(true, false)
        assertEquals(expected, found)
    }

    @Test
    fun `beside a note, a folder the task does not write is left out`() = runTest {
        val beside = mapOf("note" to "Arepas", "folder" to "Desserts")
        val said = said("make study cards of Arepas", beside)
        val found = listOf("- make_cards, Arepas" in said, "of the note named alone" in said)
        val expected = listOf(true, true)
        assertEquals(expected, found)
    }

    @Test
    fun `beside a note, a folder only the pasted text writes is left out`() = runTest {
        val task = "Crea una nota del archivo adjunto, con sus tarjetas de estudio\n\n" +
            "Guía de arepas\nLa masa lleva agua."

        val beside = mapOf("note" to "Arepas", "folder" to "Guía de arepas")
        val said = said(task, beside)
        val found = listOf("- make_cards, Arepas" in said, "of the note named alone" in said)
        val expected = listOf(true, true)
        assertEquals(expected, found)
    }

    @Test
    fun `cards of no note nor folder are asked for one`() = runTest {
        val said = said("make study cards", emptyMap())
        val isAsked = "make_cards needs the note" in said
        assertEquals(true, isAsked)
    }
}
