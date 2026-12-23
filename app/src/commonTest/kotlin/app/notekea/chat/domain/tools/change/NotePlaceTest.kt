package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** Two notes are compared by the names their files take, and by their folders when both are said. */
class NotePlaceTest {
    private fun made(title: String, folder: String? = null) = NotePlace.of(
        PlannedStep(
            ActionKind.CREATE_NOTE,
            mapOf(ActionField.TITLE to title) + listOfNotNull(folder?.let { ActionField.FOLDER to it })
        )
    )

    @Test
    fun `a title is the name its file takes, and a folder not said may be any`() {
        val ideas = NotePlace.of(RelativePath("Projects/Ideas.md"))

        assertEquals(
            listOf(true, true, true, false, false),
            listOf(
                made("ideas?"),
                made("Ideas.md", "/projects/"),
                NotePlace.named("Ideas"),
                made("Ideas", "Archive"),
                made("Ideas 2")
            ).map { it.isSame(ideas) }
        )
    }

    @Test
    fun `a note at the root is in no other folder, and named by its name alone it is in any`() {
        val root = NotePlace.of(RelativePath("Ideas.md"))
        val archived = NotePlace.named("Archive/Ideas")

        assertEquals(
            listOf(false, true),
            listOf(root.isSame(archived), NotePlace.named("Ideas").isSame(archived))
        )
    }

    @Test
    fun `a note is the same however its name and its folder write their accents`() {
        assertEquals(
            listOf(true, false),
            listOf("Trips/M\u00E9xico", "Trips/Mexico").map {
                made("Caf\u00E9", it).isSame(NotePlace.of(RelativePath("Trips/Me\u0301xico/Cafe\u0301.md")))
            }
        )
    }
}
