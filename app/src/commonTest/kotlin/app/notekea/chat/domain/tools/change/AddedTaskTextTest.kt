package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A task the person writes is added whatever words it holds: "Add pay the property tax to Finances" refused every
 * add_task, as "property" was read as another change (the code review of 2026-12-01).
 */
class AddedTaskTextTest {
    private suspend fun said(task: String, text: String, asked: AskedChange): String {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf(entry(path = "Finances.md")),
            task = task,
            openNote = null,
            reading = Asked(web = "", changes = setOf(asked))
        )

        return ChangeTools
            .addTask
            .run(
                call = ToolCall(
                    name = ChangeTools.addTask.name,
                    arguments = mapOf("note" to "Finances", "text" to text)
                ),
                context = context
            )
            .forModel
            .substringBefore(delimiter = ".")
    }

    @Test
    fun `a task whose text the task adds is added, though its words name another change`() =
        runTest {
            assertEquals(
                expected = listOf("add_task: added", "add_task: added"),
                actual = listOf(
                    said(
                        task = "Add pay the property tax to Finances",
                        text = "Pay the property tax",
                        asked = AskedChange.ADD_TASK
                    ),
                    said(
                        task = "añade revisar las etiquetas del archivo a Finances",
                        text = "Revisar las etiquetas del archivo",
                        asked = AskedChange.ADD_TEXT
                    )
                )
            )
        }

    @Test
    fun `a task the task does not add is still not added where it asks for another change`() =
        runTest {
            assertEquals(
                expected = listOf("add_task: not added", "add_task: not added"),
                actual = listOf(
                    said(
                        task = "tag Finances with taxes",
                        text = "Tag Finances with taxes",
                        asked = AskedChange.TAG
                    ),
                    said(
                        task = "set the property status of Finances to done",
                        text = "Set status to done",
                        asked = AskedChange.PROPERTY
                    )
                )
            )
        }
}
