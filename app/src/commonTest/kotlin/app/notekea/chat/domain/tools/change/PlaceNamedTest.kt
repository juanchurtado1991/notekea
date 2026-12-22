package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlin.test.Test
import kotlin.test.assertEquals

/** A new folder is named only where the request says it goes. */
class PlaceNamedTest {
    private fun isNamed(task: String, folder: String, place: String?): Boolean = PlaceNamed.of(
        ActionField.FOLDER,
        folder,
        title = null,
        context = ToolContext(
            VAULT,
            listOf(entry("Projects/Garden plan.md")),
            task,
            null,
            reading = place?.let { Asked("", emptySet(), place = it) }
        )
    )

    @Test
    fun `a folder the vault lacks is named only among the words that say where, one it has by its words`() {
        val asked = "save the recipe${PastedText.ASKED_BACK}Where?${PastedText.ANSWERS}in Drinks"

        val named = listOf(
            isNamed("make me some flashcards", "Flashcards", ""),
            isNamed("in a new Cards folder", "Cards", "a new Cards folder"),
            isNamed("make cards of it in Projects", "Projects", ""),
            isNamed("ponla en Biología", "Biologia", "en Biología"),
            isNamed(asked, "Drinks", ""),
            isNamed("mets-la dans Boissons", "Boissons", null)
        )

        assertEquals(
            listOf(false, true, true, true, true, true),
            named
        )
    }

    // "Projects/Web" was a folder the vault lacks where it is Work/Projects/Web, and was left out (2026-12-21).
    @Test
    fun `a folder of the vault is known by the last names of its path`() {
        val context = ToolContext(
            VAULT,
            listOf(entry("Work/Projects/Web/Site.md")),
            "make a note called Launch, for Projects/Web",
            null,
            reading = Asked("", emptySet(), place = "")
        )

        assertEquals(
            listOf(true, false),
            listOf("Projects/Web", "Launch").map {
                PlaceNamed.of(ActionField.FOLDER, it, context, null)
            }
        )
    }
}
