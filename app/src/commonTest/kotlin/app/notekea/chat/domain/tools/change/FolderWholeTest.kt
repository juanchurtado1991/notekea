package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A folder the task names means all of its notes. */
class FolderWholeTest {
    private val notes = listOf(
        "Ideas/Local AI.md",
        "Ideas/Related notes.md",
        "Ideas2/Other.md",
        "Home.md",
        "Projects/Site.md",
        "Diseño/Logo.md",
        "Diseño/Colores.md",
        "Recetas de cocina/Arepas.md",
        "Recetas de cocina/Sopa.md",
        "___/One.md",
        "___/Two.md"
    )

    @Test
    fun `several notes named where one is guessed are told as open, never that it is the one meant`() = runTest {
        val home = RelativePath("Home.md")

        val told = listOf(false, true).map { isGuessed ->
            val frame = TaskFrame(listOf(FrameTarget(home, isGuessed = isGuessed)), FrameCount.ONE, listOf(home))
            val context = ToolContext(VAULT, notes.map { entry(it) }, TurnTask("verschieb sie"), null, frame = frame)
            val moved = "Home\nIdeas/Local AI"
            "The task means Home" in replyOf(ChangeTools.move, context, "notes" to moved, "target" to "Projects")
        }

        assertEquals(listOf(true, false), told)
    }

    private suspend fun said(task: String, moved: String, target: String = "Projects"): String {
        val context = ToolContext(
            VAULT,
            notes.map { entry(it) },
            TurnTask(task),
            null,
            frame = TaskFrame(
                emptyList(),
                FrameCount.ONE,
                notes.map { RelativePath(it) }
            )
        )

        return replyOf(ChangeTools.move, context, "notes" to moved, "target" to target).substringBefore(".")
    }

    @Test
    fun `all the notes of a folder the task names are moved, part of it or a folder it does not name is held`() =
        runTest {
            val both = "Ideas/Local AI\nIdeas/Related notes"

            val logo = "Diseño/Logo\nDiseño/Colores"
            val recipes = "Recetas de cocina/Arepas\nRecetas de cocina/Sopa"

            assertEquals(
                listOf(
                    "move: added",
                    "move: not added yet",
                    "move: not added yet",
                    "move: added",
                    "move: added",
                    "move: not added yet",
                    "move: not added yet",
                    "move: not added yet"
                ),
                listOf(
                    said("mueve las ideas a la carpeta Projects", both),
                    said("mueve la idea a la carpeta Projects", both),
                    said(
                        "mueve las ideas a la carpeta Projects",
                        "Ideas/Local AI\nHome"
                    ),
                    said("mueve lo de diseno a Projects", logo),
                    said("mueve las recetas de cocina a Projects", recipes),
                    said("pon la nota en ideas", both, "Ideas"),
                    said("pon la nota en diseno", logo, "Diseño"),
                    said("mueve las de ___ a Projects", "___/One\n___/Two")
                )
            )
        }
}
