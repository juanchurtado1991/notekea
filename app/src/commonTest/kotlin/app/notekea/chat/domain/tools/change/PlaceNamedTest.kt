package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A fresh batch, 2026-12-13: "make me some flashcards from my garden plan" put the cards in a folder "Flashcards" the
 * vault does not have, then asked where to save them. A new folder is named only where the request says it goes.
 */
class PlaceNamedTest {
    private fun isNamed(task: String, folder: String, place: String?): Boolean = PlaceNamed.of(
        field = ActionField.FOLDER,
        value = folder,
        title = null,
        context = ToolContext(
            vaultPath = VAULT,
            notes = listOf(entry(path = "Projects/Garden plan.md")),
            task = task,
            openNote = null,
            reading = place?.let { Asked(web = "", changes = emptySet(), place = it) }
        )
    )

    @Test
    fun `a folder the vault lacks is named only among the words that say where, one it has by its words`() {
        val asked = "save the recipe${PastedText.ASKED_BACK}Where?${PastedText.ANSWERS}in Drinks"

        val named = listOf(
            isNamed(task = "make me some flashcards", folder = "Flashcards", place = ""),
            isNamed(task = "in a new Cards folder", folder = "Cards", place = "a new Cards folder"),
            isNamed(task = "make cards of it in Projects", folder = "Projects", place = ""),
            isNamed(task = "ponla en Biología", folder = "Biologia", place = "en Biología"),
            isNamed(task = asked, folder = "Drinks", place = ""),
            isNamed(task = "mets-la dans Boissons", folder = "Boissons", place = null)
        )

        assertEquals(
            expected = listOf(false, true, true, true, true, true),
            actual = named
        )
    }
}
