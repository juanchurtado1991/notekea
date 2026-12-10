package app.notekea.shell.data

import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The held-out suite of 2026-12-09: "agenda: go over the inspector panel" was added at the end of a meeting note,
 * and the E4B made up lines to look like its template. Text goes under the heading the step names.
 */
class AppendUnderHeadingTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store

    private suspend fun appendedUnder(heading: String?): String? {
        store.texts[MEETING] = "# Call\n\n## Agenda\n\n- \n\n## Decisions\n\n- Ship it\n"

        fixture.run(
            listOf(entry(path = MEETING.value)),
            ActionStep(
                kind = ActionKind.APPEND_TEXT,
                notes = listOf(MEETING),
                text = "- Go over the inspector panel",
                line = heading
            )
        )

        return store.texts[MEETING]
    }

    @Test
    fun `text goes under the heading it names, in the template's empty item, else at the end`() =
        runTest {
            assertEquals(
                expected = listOf(
                    "# Call\n\n## Agenda\n\n- Go over the inspector panel\n\n## Decisions\n\n- Ship it\n",
                    "# Call\n\n## Agenda\n\n- \n\n## Decisions\n\n- Ship it\n- Go over the inspector panel\n"
                ),
                actual = listOf(appendedUnder(heading = "## Agenda"), appendedUnder(heading = "Notes"))
            )
        }

    private companion object {
        val MEETING = RelativePath(value = "Meetings/Call.md")
    }
}
