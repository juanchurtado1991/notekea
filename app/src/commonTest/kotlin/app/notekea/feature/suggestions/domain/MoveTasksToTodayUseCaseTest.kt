package app.notekea.feature.suggestions.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.templates.TodayNote
import app.notekea.feature.suggestions.domain.finders.TasksLeftFinder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class MoveTasksToTodayUseCaseTest {
    private val store = FakeNoteContentStore()
    private val today = RelativePath("journal/2026-12-05.md")
    private val old = "journal/2026-12-03.md"

    private val move = MoveTasksToTodayUseCase(
        store,
        ApplyLinkUpdatesUseCase(store),
        TodayNote { today }
    )

    private fun leftOf(text: String): Suggestion.TasksLeft {
        store.texts[RelativePath(old)] = text
        val look = SuggestionFixtures.lookOf(mapOf(old to text))
        return TasksLeftFinder().of(look).single()
    }

    @Test
    fun `the open tasks go to the end of today's note, and the old note keeps the rest`() = runTest {
        store.texts[today] = "# Today\n\n- [ ] Already here\n"

        val left = leftOf("Morning\n- [ ] Call the plumber\n- [x] Pay rent\n  - [ ] Milk\nEnd")

        move(VAULT, left)

        assertEquals(
            listOf(
                "# Today\n\n- [ ] Already here\n\n- [ ] Call the plumber\n- [ ] Milk\n",
                "Morning\n- [x] Pay rent\nEnd"
            ),
            listOf(store.texts[today], store.texts[RelativePath(old)])
        )
    }

    @Test
    fun `a task whose line changed since it was found stays where it is`() = runTest {
        store.texts[today] = ""
        val left = leftOf("- [ ] Call the plumber\n- [ ] Buy milk\n")
        store.texts[RelativePath(old)] = "- [x] Call the plumber\n- [ ] Buy milk\n"
        move(VAULT, left)

        assertEquals(
            listOf("- [ ] Buy milk\n", "- [x] Call the plumber\n"),
            listOf(store.texts[today], store.texts[RelativePath(old)])
        )
    }

    @Test
    fun `a task moves with the lines under it, and one written on since it was found stays`() = runTest {
        store.texts[today] = ""

        val left = leftOf("Plan\n- [ ] Trip\n  - [ ] Tickets\n  - [x] Hotel\n- [ ] Call\nDone.")

        val written = "Plan\n- [ ] Trip\n  - [ ] Tickets\n  - [x] Hotel\n- [ ] Call Ana\nDone."
        store.texts[RelativePath(old)] = written
        move(VAULT, left)

        assertEquals(
            listOf("- [ ] Trip\n  - [ ] Tickets\n  - [x] Hotel\n", "Plan\n- [ ] Call Ana\nDone."),
            listOf(store.texts[today], store.texts[RelativePath(old)])
        )
    }
}
