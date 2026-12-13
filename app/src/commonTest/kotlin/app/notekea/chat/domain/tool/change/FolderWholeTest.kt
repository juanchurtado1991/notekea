package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 34 (4-bit batch 17e, 2026-12-12): "mueve las ideas a la carpeta Projects" was framed as one note, and the
 * move of both notes of Ideas was held to ask which. A folder the task names means all of its notes.
 */
class FolderWholeTest {
    private val notes = listOf(
        "Ideas/Local AI.md",
        "Ideas/Related notes.md",
        "Ideas2/Other.md",
        "Home.md",
        "Diseño/Logo.md",
        "Diseño/Colores.md",
        "Recetas de cocina/Arepas.md",
        "Recetas de cocina/Sopa.md",
        "___/One.md",
        "___/Two.md"
    )

    private suspend fun said(task: String, moved: String, target: String = "Projects"): String {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = notes.map { entry(path = it) },
            task = task,
            openNote = null,
            frame = TaskFrame(
                targets = emptyList(),
                count = FrameCount.ONE,
                candidates = notes.map { RelativePath(value = it) }
            )
        )

        val call = ToolCall(
            name = ChangeTools.move.name,
            arguments = mapOf("notes" to moved, "target" to target)
        )

        return ChangeTools
            .move
            .run(call = call, context = context)
            .forModel
            .substringBefore(delimiter = ".")
    }

    @Test
    fun `all the notes of a folder the task names are moved, part of it or a folder it does not name is held`() =
        runTest {
            val both = "Ideas/Local AI\nIdeas/Related notes"

            val logo = "Diseño/Logo\nDiseño/Colores"
            val recipes = "Recetas de cocina/Arepas\nRecetas de cocina/Sopa"

            assertEquals(
                expected = listOf(
                    "move: added",
                    "move: not added yet",
                    "move: not added yet",
                    "move: added",
                    "move: added",
                    "move: not added yet",
                    "move: not added yet",
                    "move: not added yet"
                ),
                actual = listOf(
                    said(task = "mueve las ideas a la carpeta Projects", moved = both),
                    said(task = "mueve la idea a la carpeta Projects", moved = both),
                    said(
                        task = "mueve las ideas a la carpeta Projects",
                        moved = "Ideas/Local AI\nHome"
                    ),
                    said(task = "mueve lo de diseno a Projects", moved = logo),
                    said(task = "mueve las recetas de cocina a Projects", moved = recipes),
                    said(task = "pon la nota en ideas", moved = both, target = "Ideas"),
                    said(task = "pon la nota en diseno", moved = logo, target = "Diseno"),
                    said(task = "mueve las de ___ a Projects", moved = "___/One\n___/Two")
                )
            )
        }
}
