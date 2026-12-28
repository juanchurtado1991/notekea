package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/**
 * The chat's changes: task markers, fresh ticks, Undo of a note written in, missing notes, ambiguous links, templates.
 */
class VaultActionRunnerFixesTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store
    private val notes = listOf(entry(HOME.value))

    @Test
    fun `a task is one line under a list, a blank note gets no gap, and a code block is closed first`() = runTest {
        store.texts[HOME] = "# Home\n\n- [ ] a\n"
        store.texts[BLANK] = "\n"
        store.texts[CODE] = "```\nprint(1)\n"

        fixture.run(
            notes,
            task("[ ] Buy milk", "2027-02-30"),
            task("- [x] Call\nmom", "2027-02-03"),
            appended(BLANK, "First"),
            appended(CODE, "After")
        )

        assertEquals(
            listOf(
                "# Home\n\n- [ ] a\n- [ ] Buy milk\n- [ ] Call mom 📅 2027-02-03\n",
                "First\n",
                "```\nprint(1)\n```\n\nAfter\n"
            ),
            listOf(store.texts[HOME], store.texts[BLANK], store.texts[CODE])
        )
    }

    // The review of 2026-12-20: a box written with no space after it stayed in the task's text ("- [ ] [ ]Buy milk").
    @Test
    fun `a task's box written with no space after it and a heading's marks are not its text`() = runTest {
        store.texts[HOME] = "# Home\n"

        fixture.run(
            notes,
            task("[ ]Buy milk"),
            task("- [x]Buy eggs"),
            task("# Buy bread")
        )

        assertEquals(
            "# Home\n\n- [ ] Buy milk\n- [ ] Buy eggs\n- [ ] Buy bread\n",
            store.texts[HOME]
        )
    }

    // The third review of 2026-12-20: a link's text read as a box ("- [ ] (https://x.com) launch thread").
    @Test
    fun `a link that opens a task's words is no box`() = runTest {
        store.texts[HOME] = "# Home\n"

        fixture.run(
            notes,
            task("[X](https://x.com) launch thread"),
            task("- [x](https://x.com) reply")
        )

        assertEquals(
            "# Home\n\n- [ ] [X](https://x.com) launch thread\n- [ ] [x](https://x.com) reply\n",
            store.texts[HOME]
        )
    }

    // Held-out 2 (2026-12-12): "ponle un total a la tabla" had no way to add a row to the table ending Budget 2026.
    @Test
    fun `a row after a table ending a note joins it, other text keeps its blank line`() = runTest {
        store.texts[HOME] = "# Budget\n\n| Item | Spent |\n|---|---|\n| Books | 190 |\n"
        store.texts[BLANK] = "| A | B |\n"

        fixture.run(
            notes,
            appended(HOME, "| Total | 190 |"),
            appended(BLANK, "After")
        )

        assertEquals(
            listOf(
                "# Budget\n\n| Item | Spent |\n|---|---|\n| Books | 190 |\n| Total | 190 |\n",
                "| A | B |\n\nAfter\n"
            ),
            listOf(store.texts[HOME], store.texts[BLANK])
        )
    }

    @Test
    fun `a task the plan added is ticked after it, and two identical lines are both ticked`() = runTest {
        store.texts[HOME] = "# Home\n\n- [ ] Water\n- [ ] Water\n"

        fixture.run(
            notes,
            task("Call mom"),
            done("Call mom"),
            done("Water").copy(section = "Home"),
            done("Water").copy(section = "Home")
        )

        assertEquals(
            "# Home\n\n- [x] Water\n- [x] Water\n- [x] Call mom\n",
            store.texts[HOME]
        )
    }

    @Test
    fun `a daily note the plan made is trashed by Undo only while the person has not written in it`() = runTest {
        val untouched = ChatRunnerFixture()
        store.texts[DAILY] = ""
        untouched.store.texts[DAILY] = ""

        val written = fixture.run(notes, dailyTask())
        val left = untouched.run(notes, dailyTask())

        store.texts[DAILY] = store.texts[DAILY] + "Mine\n"
        fixture.undo(written)
        untouched.undo(left)

        assertEquals(
            listOf(emptyList<RelativePath>(), listOf(DAILY)),
            listOf(
                fixture.trash.trashed.toList(),
                untouched.trash.trashed.toList()
            )
        )
    }

    @Test
    fun `a property on a note not there fails, and a link to a shared name is written by its path`() = runTest {
        store.texts[HOME] = "# Home\n"
        val shared = notes + listOf("Books/Dune.md", "Old/Dune.md").map { entry(it) }

        val missing = fixture.run(
            notes,
            ActionStep(
                ActionKind.SET_PROPERTY,
                listOf(RelativePath("Gone.md")),
                property = "status",
                value = "done"
            )
        )

        fixture.run(
            shared,
            ActionStep(
                ActionKind.LINK_NOTES,
                listOf(HOME),
                target = RelativePath("Books/Dune.md")
            )
        )

        assertEquals(
            listOf<Any?>(
                Outcome.Failure(ActionProblem.UnknownNote("Gone")),
                "# Home\n\n[[Books/Dune]]\n"
            ),
            listOf(missing, store.texts[HOME])
        )
    }

    @Test
    fun `a note from a template goes with Undo, and a move or a trash that cannot be done fails`() = runTest {
        store.texts[HOME] = "# Home\n"
        store.texts[TEMPLATE] = "## Agenda\n"
        fixture.operations.existing += RelativePath("Archive/Home.md")

        val made = fixture.run(
            notes,
            ActionStep(ActionKind.CREATE_NOTE, title = "Standup", template = TEMPLATE)
        )

        fixture.undo(made)

        val moved = fixture.run(
            notes,
            ActionStep(
                ActionKind.MOVE,
                listOf(HOME),
                target = RelativePath("Archive")
            )
        )

        val refused = NotesError.OperationFailed(HOME.value)
        fixture.trash.outcome = Outcome.Failure(refused)

        val trashed = fixture.run(
            notes,
            ActionStep(ActionKind.TRASH, listOf(HOME))
        )

        assertEquals(
            listOf(true, true, true),
            listOf(
                RelativePath(value = "Standup.md") in fixture.trash.trashed,
                moved is Outcome.Failure,
                trashed is Outcome.Failure
            )
        )
    }

    // The user suite of 2026-12-09: a meeting note from the template had its title twice, the chat's and the
    // template's {{title}}.
    @Test
    fun `a note from a template has the template's title once`() = runTest {
        store.texts[TEMPLATE] = "# {{title}}\n\n## Agenda\n"

        fixture.run(
            notes,
            ActionStep(ActionKind.CREATE_NOTE, title = "Standup", template = TEMPLATE)
        )

        val made = store.texts[RelativePath("Standup.md")].orEmpty()

        assertEquals(
            1,
            Regex(pattern = "(?m)^# Standup$").findAll(made).count()
        )
    }

    // Held-out 20 (2026-12-12): the day a note from a template is for reaches the template's date.
    @Test
    fun `a note from a template for another day is dated that day`() = runTest {
        store.texts[TEMPLATE] = "date: {{date}}\n# {{title}}\n"

        fixture.run(
            notes,
            ActionStep(
                ActionKind.CREATE_NOTE,
                title = "Standup",
                template = TEMPLATE,
                due = "2027-03-04"
            )
        )

        assertEquals(
            true,
            "date: 2027-03-04" in store.texts[RelativePath("Standup.md")].orEmpty()
        )
    }

    // The review of 2026-12-28: it left a note with its title alone, said done. The note that was made is taken back.
    @Test
    fun `a note from a template that cannot be read fails, and leaves no note`() = runTest {
        val made = fixture.run(
            notes,
            ActionStep(ActionKind.CREATE_NOTE, title = "Standup", template = TEMPLATE)
        )

        assertEquals(
            listOf<Any>(Outcome.Failure(ActionProblem.UnknownNote("Meeting")), true),
            listOf(made, RelativePath("Standup.md") in fixture.trash.trashed)
        )
    }

    // A11: a trash cannot be taken back, so a plan that failed after one left the note in the trash.
    @Test
    fun `a plan whose last step fails leaves the note it trashed in place`() = runTest {
        fixture.operations.existing += HOME

        val failed = fixture.run(
            notes,
            ActionStep(ActionKind.TRASH, listOf(HOME)),
            ActionStep(
                ActionKind.MOVE,
                listOf(BLANK),
                target = RelativePath("..")
            )
        )

        assertEquals(
            listOf<Any>(true, emptyList<RelativePath>()),
            listOf(
                failed is Outcome.Failure,
                fixture.trash.trashed.toList()
            )
        )
    }

    // The code review of 2026-12-01: the task on the card ticked by hand meanwhile, Do it ticked a shorter one.
    @Test
    fun `a task the card names, no longer open, ticks no other its words hold`() = runTest {
        val before = "# Home\n\n- [x] Pay rent and utilities\n- [ ] Pay rent\n"
        store.texts[HOME] = before

        val ticked = fixture.run(notes, done("Pay rent and utilities"))

        assertEquals(
            listOf<Any?>(true, before),
            listOf(ticked is Outcome.Failure, store.texts[HOME])
        )
    }

    // The review of 2026-12-22: linked as the vault was before the plan, a new note got "[[./Plan]]".
    @Test
    fun `a note the plan makes or renames is linked by its name, and one a wiki link cannot hold by its path`() =
        runTest {
            store.texts[HOME] = "# Home\n"
            store.texts[BLANK] = "\n"
            store.texts[SHARP] = "\n"

            fixture.run(
                notes + entry(BLANK.value) + entry(SHARP.value),
                ActionStep(ActionKind.CREATE_NOTE, title = "Plan", content = listOf(NoteDraft(PLAN, "Mine"))),
                linked(PLAN),
                ActionStep(ActionKind.RENAME, listOf(BLANK), title = "Ideas"),
                linked(RelativePath("Ideas.md")),
                linked(SHARP)
            )

            assertEquals(
                "# Home\n\n[[Plan]]\n\n[[Ideas]]\n\n[C# notes](C%23%20notes.md)\n",
                store.texts[HOME]
            )
        }

    private fun linked(target: RelativePath) = ActionStep(ActionKind.LINK_NOTES, listOf(HOME), target = target)

    private fun task(
        text: String,
        due: String? = null
    ) = ActionStep(ActionKind.ADD_TASK, listOf(HOME), text = text, due = due)

    private fun dailyTask() = ActionStep(ActionKind.ADD_TASK, text = "Call mom")

    private fun done(text: String) = ActionStep(
        ActionKind.COMPLETE_TASK,
        listOf(HOME),
        text = text
    )

    private fun appended(
        note: RelativePath,
        text: String
    ) = ActionStep(ActionKind.APPEND_TEXT, listOf(note), text = text)

    @Test
    fun `a new note written in while its template is filled in is left as the person has it`() = runTest {
        val standup = RelativePath("Standup.md")
        store.texts[TEMPLATE] = "## Agenda\n"

        store.onRead = {
            if (store.reads.count { it == standup } == 2) store.texts[standup] = "Mine"
        }

        val made = fixture.run(
            notes,
            ActionStep(ActionKind.CREATE_NOTE, title = "Standup", template = TEMPLATE)
        )

        fixture.undo(made)

        assertEquals(
            listOf("Mine", false),
            listOf(store.texts[standup], standup in fixture.trash.trashed)
        )
    }

    private companion object {
        val HOME = RelativePath("Home.md")
        val BLANK = RelativePath("Blank.md")
        val CODE = RelativePath("Code.md")
        val PLAN = RelativePath("Plan.md")
        val SHARP = RelativePath("C# notes.md")
        val DAILY = RelativePath("journal/2026-11-10.md")
        val TEMPLATE = RelativePath("templates/Meeting.md")
    }
}
