package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.core.notes.domain.NoteFixtures
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A fresh batch, 2026-12-13: "make me some flashcards from my garden plan" put the cards in a folder "Flashcards" the
 * vault does not have, then asked where to save them. A new folder is named only when the task asks for a folder.
 */
class PlaceNamedTest {
    private val notes = listOf(NoteFixtures.entry(path = "Projects/Garden plan.md"))

    @Test
    fun `a folder the vault lacks is named only when the task asks for a folder, one it has by its words`() {
        val named = listOf(
            "make me some flashcards from my garden plan" to "Flashcards",
            "make flashcards of my garden plan in a new Flashcards folder" to "Flashcards",
            "make flashcards of my garden plan in Projects" to "Projects",
            "make it a proper recipe, in Drinks" to "Drinks",
            "guarda la receta en Biología" to "Biologia",
            "pon el menú en Café" to "Café"
        ).map { (task, folder) ->
            PlaceNamed.of(
                field = ActionField.FOLDER,
                value = folder,
                task = task,
                title = null,
                notes = notes
            )
        }

        assertEquals(
            expected = listOf(false, true, true, true, true, true),
            actual = named
        )
    }
}
