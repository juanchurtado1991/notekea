package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.shell.data.chat.CurrentTasks
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A line changed by the chat: written in place at Do it, written back by Undo, and never a guess. */
class VaultActionRunnerLineTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store
    private val notes = listOf(entry(DAY.value))

    private fun changed(
        text: String,
        line: String
    ) = ActionStep(ActionKind.CHANGE_LINE, listOf(DAY), line = line, text = text)

    @Test
    fun `the line is changed in place, and Undo writes it back`() = runTest {
        val before = "# Friday\n- 10:00 Interview with Ana\n- 12:00 Lunch\n"
        store.texts[DAY] = before

        val done = fixture.run(
            notes,
            changed(line = "- 10:00 Interview with Ana", text = "- 16:00 Interview with Ana")
        )

        val after = store.texts[DAY]
        fixture.undo(done)

        assertEquals(
            listOf("# Friday\n- 16:00 Interview with Ana\n- 12:00 Lunch\n", before),
            listOf(after, store.texts[DAY])
        )
    }

    @Test
    fun `a line is taken out alone, Undo writes it back, and one no longer there leaves the note as it was`() =
        runTest {
            val before = "---\ntags: [books]\n---\n# List\r\n- [ ] [[Deep Work]]\r\n- [ ] [[Dune]]\r\n"

            store.texts[DAY] = before

            val removed = ActionStep(
                ActionKind.REMOVE_LINE,
                listOf(DAY),
                line = "- [ ] [[Deep Work]]"
            )

            val done = fixture.run(notes, removed)
            val after = store.texts[DAY]
            val again = fixture.run(notes, removed)
            val kept = store.texts[DAY]
            fixture.undo(done)

            assertEquals(
                listOf(
                    "---\ntags: [books]\n---\n# List\r\n- [ ] [[Dune]]\r\n",
                    Outcome.Failure(ActionProblem.UnknownLine("- [ ] [[Deep Work]]")),
                    after,
                    before
                ),
                listOf(after, again, kept, store.texts[DAY])
            )
        }

    @Test
    fun `a line no longer in the note fails the plan and leaves the note as it was`() = runTest {
        val before = "# Friday\n- 12:00 Lunch\n"
        store.texts[DAY] = before

        val done = fixture.run(
            notes,
            changed(line = "- 10:00 Interview with Ana", text = "- 16:00 Interview with Ana")
        )

        assertEquals(
            listOf(
                Outcome.Failure(ActionProblem.UnknownLine("- 10:00 Interview with Ana")),
                before
            ),
            listOf(done, store.texts[DAY])
        )
    }

    // The sixth review, 2026-12-26: with the card's line gone, one that holds its words was changed in its place.
    @Test
    fun `a line that only holds the card's words, or tells another date, is not the card's`() = runTest {
        val held = "- [ ] Appeler maman pour le voyage\n- [x] Appeler maman\n- [ ] Appeler maman 📅 2026-12-28\n"
        val task = "Appeler maman"

        val steps = listOf(
            ActionStep(ActionKind.COMPLETE_TASK, listOf(DAY), text = task),
            ActionStep(ActionKind.COMPLETE_TASK, listOf(DAY), text = "$task 📅 2026-12-21"),
            changed("- [ ] $task ce soir", "- [ ] $task"),
            changed("- [ ] $task ce soir", "- [ ] $task 📅 2026-12-21"),
            ActionStep(ActionKind.REMOVE_LINE, listOf(DAY), line = "- [ ] $task")
        )

        val left = steps.map { step ->
            store.texts[DAY] = held
            fixture.run(notes, step) to store.texts[DAY]
        }

        assertEquals(
            steps.map { step ->
                val line = step.line
                val gone = line?.let(ActionProblem::UnknownLine) ?: ActionProblem.UnknownTask(step.text.orEmpty())
                Outcome.Failure(gone) to held
            },
            left
        )
    }

    @Test
    fun `the card's line written with other marks since is still it`() = runTest {
        store.texts[DAY] = "* Milk\n+ [ ] **Call** mom 📅 2026-12-28\n"

        fixture.run(
            notes,
            changed("- Oat milk", "- Milk"),
            changed("- [ ] Call dad", "- [ ] Call mom 📅 2026-12-28")
        )

        assertEquals("- Oat milk\n- [ ] Call dad\n", store.texts[DAY])
    }

    // The index keeps a task's date apart from its text, so the card lost it and the first of the two was ticked.
    @Test
    fun `of two tasks told apart by their dates, the one the plan names is ticked`() = runTest {
        val note = "# Home\n- [ ] Water 📅 2026-12-26\n- [ ] Water 📅 2027-01-02\n"
        store.texts[DAY] = note
        val indexed = listOf(entry(DAY.value, metadata = NoteMetadata.NONE.copy(tasks = CurrentTasks.of(note))))
        val fields = mapOf(ActionField.NOTE to DAY.nameWithoutExtension, ActionField.TEXT to "Water 📅 2027-01-02")
        val planned = listOf(PlannedStep(ActionKind.COMPLETE_TASK, fields + (ActionField.SECTION to "Home")))

        val card = (CheckPlanUseCase()(planned, indexed, null) as Outcome.Success).value
        fixture.run(indexed, *card.toTypedArray())

        val left = store.texts[DAY].orEmpty()
        val ticked = left.lines().filter { it.startsWith("- [x]") }
        assertEquals(listOf(1, true), listOf(ticked.size, ticked.all { "2027-01-02" in it }))
    }

    private companion object {
        val DAY = RelativePath("Journal/2026-11-20.md")
    }
}
