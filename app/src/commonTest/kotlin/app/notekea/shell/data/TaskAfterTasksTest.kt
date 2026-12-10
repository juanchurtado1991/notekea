package app.notekea.shell.data

import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The third held-out batch, 2026-12-10: "add a task to the notekea launch" went under "## Risks", the note's end. A
 * task goes after the note's last task, never one in a code block; with none, at the end.
 */
class TaskAfterTasksTest {
    private val fixture = ChatRunnerFixture()

    private suspend fun added(text: String): String? {
        fixture.store.texts[LAUNCH] = text

        fixture.run(
            listOf(entry(path = LAUNCH.value)),
            ActionStep(kind = ActionKind.ADD_TASK, notes = listOf(LAUNCH), text = "Send the beta")
        )

        return fixture.store.texts[LAUNCH]
    }

    @Test
    fun `a task goes after the last task, else at the end`() = runTest {
        assertEquals(
            expected = listOf(
                "## Goals\n\n- [x] Editor\n- [ ] Demo\n- [ ] Send the beta\n\n## Risks\n\nMeetings.\n",
                "## Risks\n\n```\n- [ ] not a task\n```\n\n- [ ] Send the beta\n"
            ),
            actual = listOf(
                added(text = "## Goals\n\n- [x] Editor\n- [ ] Demo\n\n## Risks\n\nMeetings.\n"),
                added(text = "## Risks\n\n```\n- [ ] not a task\n```\n")
            )
        )
    }

    private companion object {
        val LAUNCH = RelativePath(value = "Projects/Launch.md")
    }
}
