package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.templates.TodayNote
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Moving last week's open tasks to today's note: added there first, then taken out of the old note. */
class MoveTasksToTodayUseCaseTest {
    private val store = FakeNoteContentStore()
    private val today = RelativePath(value = "Journal/2026-12-05.md")
    private val old = "Journal/2026-12-03.md"

    private val move = MoveTasksToTodayUseCase(
        noteContentStore = store,
        applyLinkUpdates = ApplyLinkUpdatesUseCase(noteContentStore = store),
        todayNote = TodayNote { today }
    )

    private fun leftOf(text: String): Suggestion.TasksLeft {
        store.texts[RelativePath(value = old)] = text
        val look = SuggestionFixtures.lookOf(texts = mapOf(old to text))
        return TasksLeftFinder().of(look = look).single()
    }

    @Test
    fun `the open tasks go to the end of today's note, and the old note keeps the rest`() =
        runTest {
            store.texts[today] = "# Today\n\n- [ ] Already here\n"

            val left =
                leftOf(text = "Morning\n- [ ] Call the plumber\n- [x] Pay rent\n  - [ ] Milk\nEnd")

            move(vaultPath = VAULT, left = left)

            assertEquals(
                expected = listOf(
                    "# Today\n\n- [ ] Already here\n\n- [ ] Call the plumber\n- [ ] Milk\n",
                    "Morning\n- [x] Pay rent\nEnd"
                ),
                actual = listOf(store.texts[today], store.texts[RelativePath(value = old)])
            )
        }

    @Test
    fun `a task whose line changed since it was found stays where it is`() = runTest {
        store.texts[today] = ""
        val left = leftOf(text = "- [ ] Call the plumber\n- [ ] Buy milk\n")
        store.texts[RelativePath(value = old)] = "- [x] Call the plumber\n- [ ] Buy milk\n"
        move(vaultPath = VAULT, left = left)

        assertEquals(
            expected = listOf("- [ ] Buy milk\n", "- [x] Call the plumber\n"),
            actual = listOf(store.texts[today], store.texts[RelativePath(value = old)])
        )
    }

    // The suggestions' review: nested tasks lost their place, and a line written on since was cut.
    @Test
    fun `a task moves with the lines under it, and one written on since it was found stays`() =
        runTest {
            store.texts[today] = ""

            val left =
                leftOf(text = "Plan\n- [ ] Trip\n  - [ ] Tickets\n  - [x] Hotel\n- [ ] Call\nDone.")

            val written = "Plan\n- [ ] Trip\n  - [ ] Tickets\n  - [x] Hotel\n- [ ] Call Ana\nDone."
            store.texts[RelativePath(value = old)] = written
            move(vaultPath = VAULT, left = left)

            assertEquals(
                expected = listOf(
                    "- [ ] Trip\n  - [ ] Tickets\n  - [x] Hotel\n",
                    "Plan\n- [ ] Call Ana\nDone."
                ),
                actual = listOf(store.texts[today], store.texts[RelativePath(value = old)])
            )
        }
}
