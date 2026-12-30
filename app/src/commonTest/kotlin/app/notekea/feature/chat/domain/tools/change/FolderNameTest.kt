package app.notekea.feature.chat.domain.tools.change

import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals

class FolderNameTest {
    private fun folder(name: String) = PlannedStep(ActionKind.CREATE_FOLDER, mapOf(ActionField.FOLDER to name))

    @Test
    fun `a folder the task does not name is asked for, one it names or answers is made`() {
        val held = listOf(
            "crea una carpeta" to "workspace blue",
            "crea una carpeta para la familia" to "IA",
            "crea una carpeta Clientes" to "Clientes",
            "crea una carpeta\\n\\nAsked back: ¿Qué nombre?\\nThe person answers: sky" to "sky"
        ).map { (task, name) ->
            ChangeMisuse.folderUnnamed(task = TurnTask(task), step = folder(name)) != null
        }

        assertEquals(listOf(true, true, false, false), held)
    }

    @Test
    fun `the new note's title names no folder, a folder written besides it does`() {
        val written = listOf(
            Triple("write a new note called Focus from my notes", "Focus", "Focus"),
            Triple("write a new note called Focus in my Focus folder", "Focus", "Focus"),
            Triple("Start a new note called Art", "Art", "Art"),
            Triple("in my Artwork folder, write a note called Art", "Artwork", "Art")
        ).map { (task, folder, title) ->
            ChangeMisuse.isPlaceWritten(folder, title = title, task = TurnTask(task))
        }

        assertEquals(listOf(false, true, false, true), written)
    }
}
