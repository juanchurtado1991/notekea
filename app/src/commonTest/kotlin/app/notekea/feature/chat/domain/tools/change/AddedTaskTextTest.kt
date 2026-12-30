package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.Asked
import app.notekea.feature.chat.domain.understand.AskedChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class AddedTaskTextTest {
    private suspend fun said(task: String, text: String, asked: AskedChange): String {
        val context = ToolContext(
            VAULT,
            listOf(entry("Finances.md")),
            TurnTask(task),
            null,
            reading = Asked("", setOf(asked)),
            words = SaidWords()
        )

        return replyOf(ChangeTools.addTask, context, "note" to "Finances", "text" to text).substringBefore(".")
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
