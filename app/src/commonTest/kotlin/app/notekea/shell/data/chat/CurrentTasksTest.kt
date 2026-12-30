package app.notekea.shell.data.chat

import app.notekea.core.common.lineEndAt
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import kotlin.test.Test
import kotlin.test.assertEquals

class CurrentTasksTest {
    @Test
    fun `a task's place is in the body its note is edited with, whatever its line endings`() {
        val notes = listOf(
            "Intro\n- [ ] Write\n",
            "Intro\r\n- [ ] Write\r\n",
            "Intro\r\nMore\r\n- [ ] Write\r\nPasted\n",
            "Intro\r\nPasted\n- [ ] Write"
        )

        val places = notes.map { note ->
            val task = CurrentTasks.of(note).single()
            listOf(task.text, task.stateIndex, task.endIndex)
        }

        val expected = notes.map { note ->
            val body = NoteDocument.fromText(note).body
            val state = body.indexOf("[ ]") + 1
            listOf("Write", state, body.lineEndAt(state))
        }

        assertEquals(expected, places)
    }

    @Test
    fun `a task written under two headings is the one of the heading it was chosen by`() {
        val note = "# Monday\n- [ ] Water\n# Friday\n- [ ] Water\n- [ ] Sweep"
        val step = ActionStep(ActionKind.COMPLETE_TASK, text = "Water")

        assertEquals(
            listOf(listOf(note.lastIndexOf("[ ] Water") + 1, note.lastIndexOf("[ ] Sweep") + 1), 3),
            listOf(
                CurrentTasks.meantBy(step.copy(section = "Friday"), note).map { it.stateIndex },
                CurrentTasks.meantBy(step, note).size
            )
        )
    }

    @Test
    fun `a task gone from under its heading is none of the others written so`() {
        val note = "# Monday\n- [ ] Water\n# Friday\n- [ ] Sweep"
        val step = ActionStep(ActionKind.COMPLETE_TASK, text = "Water", section = "Friday")

        assertEquals(listOf("Sweep"), CurrentTasks.meantBy(step, note).map { it.text })
    }
}
