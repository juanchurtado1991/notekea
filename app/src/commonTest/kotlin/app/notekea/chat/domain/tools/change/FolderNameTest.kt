package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

/** A person's first use, 2026-12-04: asked "crea una carpeta", the E4B named the folder after a color theme. */
class FolderNameTest {
    private fun folder(name: String) = PlannedStep(
        kind = ActionKind.CREATE_FOLDER,
        fields = mapOf(ActionField.FOLDER to name)
    )

    @Test
    fun `a folder the task does not name is asked for, one it names or answers is made`() {
        val held = listOf(
            "crea una carpeta" to "workspace blue",
            "crea una carpeta para la familia" to "IA",
            "crea una carpeta Clientes" to "Clientes",
            "crea una carpeta\\n\\nAsked back: ¿Qué nombre?\\nThe person answers: sky" to "sky"
        ).map { (task, name) ->
            ChangeMisuse.folderUnnamed(task = task, step = folder(name = name)) != null
        }

        assertEquals(
            expected = listOf(true, true, false, false),
            actual = held
        )
    }

    // A fresh batch, 2026-12-13: "write a new note called Focus" put the note in a folder "Focus", then asked where.
    @Test
    fun `the new note's title names no folder, a folder written besides it does`() {
        val written = listOf(
            Triple("write a new note called Focus from my notes", "Focus", "Focus"),
            Triple("write a new note called Focus in my Focus folder", "Focus", "Focus"),
            Triple("Start a new note called Art", "Art", "Art"),
            Triple("in my Artwork folder, write a note called Art", "Artwork", "Art")
        ).map { (task, folder, title) ->
            ChangeMisuse.isPlaceWritten(value = folder, title = title, task = task)
        }

        assertEquals(
            expected = listOf(false, true, false, true),
            actual = written
        )
    }
}
