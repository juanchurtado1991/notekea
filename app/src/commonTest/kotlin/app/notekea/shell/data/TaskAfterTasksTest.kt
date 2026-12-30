package app.notekea.shell.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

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
