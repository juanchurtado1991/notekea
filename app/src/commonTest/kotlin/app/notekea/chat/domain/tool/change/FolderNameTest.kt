package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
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
}
