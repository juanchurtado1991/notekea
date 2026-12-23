package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A task goes after the note's last task, never one in a code block; with none, at the end. */
class TaskAfterTasksTest {
    private val fixture = ChatRunnerFixture()

    private suspend fun added(text: String): String? {
        fixture.store.texts[LAUNCH] = text

        fixture.run(
            listOf(entry(LAUNCH.value)),
            ActionStep(ActionKind.ADD_TASK, listOf(LAUNCH), text = "Send the beta")
        )

        return fixture.store.texts[LAUNCH]
    }

    @Test
    fun `a task goes after the last task, else at the end`() = runTest {
        assertEquals(
            listOf(
                "## Goals\n\n- [x] Editor\n- [ ] Demo\n- [ ] Send the beta\n\n## Risks\n\nMeetings.\n",
                "## Risks\n\n```\n- [ ] not a task\n```\n\n- [ ] Send the beta\n"
            ),
            listOf(
                added("## Goals\n\n- [x] Editor\n- [ ] Demo\n\n## Risks\n\nMeetings.\n"),
                added("## Risks\n\n```\n- [ ] not a task\n```\n")
            )
        )
    }

    // Review of #244: a callout stays whole, an item keeps its lines, an open task goes with the open ones, and
    // the note's other line endings stay as they were.
    @Test
    fun `a task joins the last open item whole, in its callout, other lines as they were`() = runTest {
        assertEquals(
            listOf(
                "> [!todo] Week\n> - [ ] a\n> - [ ] Send the beta\n>\n> Notes\n",
                "- [ ] Report\n  ask Ana\n  - note\n- [ ] Send the beta\n\nEnd\n",
                "## Todo\n- [ ] a\n- [ ] Send the beta\n## Done\n- [x] b\n",
                "# A\r\n- [ ] a\r\n- [ ] Send the beta\r\n\r\nlast\n"
            ),
            listOf(
                added("> [!todo] Week\n> - [ ] a\n>\n> Notes\n"),
                added("- [ ] Report\n  ask Ana\n  - note\n\nEnd\n"),
                added("## Todo\n- [ ] a\n## Done\n- [x] b\n"),
                added("# A\r\n- [ ] a\r\n\r\nlast\n")
            )
        )
    }

    @Test
    fun `a task after the note's last line, which no line break ends, takes the note's own ending`() = runTest {
        assertEquals(
            listOf("# A\r\n- [ ] a\r\n- [ ] Send the beta", "# A\n- [ ] a\n- [ ] Send the beta"),
            listOf(added("# A\r\n- [ ] a"), added("# A\n- [ ] a"))
        )
    }

    private companion object {
        val LAUNCH = RelativePath("Projects/Launch.md")
    }
}
