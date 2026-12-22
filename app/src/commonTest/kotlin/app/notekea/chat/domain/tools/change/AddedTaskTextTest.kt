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
            VAULT,
            listOf(entry("Finances.md")),
            task,
            null,
            reading = Asked("", setOf(asked))
        )

        return ChangeTools
            .addTask
            .run(
                call = ToolCall(
                    ChangeTools.addTask.name,
                    mapOf("note" to "Finances", "text" to text)
                ),
                context = context
            ).forModel
            .substringBefore(".")
    }

    @Test
    fun `a task whose text the task adds is added, though its words name another change`() = runTest {
        assertEquals(
            listOf("add_task: added", "add_task: added"),
            listOf(
                said(
                    "Add pay the property tax to Finances",
                    "Pay the property tax",
                    AskedChange.ADD_TASK
                ),
                said(
                    "añade revisar las etiquetas del archivo a Finances",
                    "Revisar las etiquetas del archivo",
                    AskedChange.ADD_TEXT
                )
            )
        )
    }

    @Test
    fun `a task the task does not add is still not added where it asks for another change`() = runTest {
        assertEquals(
            listOf("add_task: not added", "add_task: not added"),
            listOf(
                said(
                    "tag Finances with taxes",
                    "Tag Finances with taxes",
                    AskedChange.TAG
                ),
                said(
                    "set the property status of Finances to done",
                    "Set status to done",
                    AskedChange.PROPERTY
                )
            )
        )
    }
}
