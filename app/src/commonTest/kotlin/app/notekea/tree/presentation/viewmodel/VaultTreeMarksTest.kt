package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Several entries chosen in the tree with Mod+click and Shift+click, and acted on together. */
@OptIn(ExperimentalCoroutinesApi::class)
class VaultTreeMarksTest : VaultTreeViewModelTestBase() {
    @Test
    fun `Mod+click chooses one more or leaves it out, and a plain click chooses one again`() = runTest(testDispatcher) {
        scanner.addNote(file(IDEAS))
        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnRowClick(path(IDEAS)))
        viewModel.onIntent(VaultTreeIntent.OnRowToggle(path(WELCOME)))
        val both = viewModel.state.value.chosen
        viewModel.onIntent(VaultTreeIntent.OnRowToggle(path(IDEAS)))
        val left = viewModel.state.value.chosen
        viewModel.onIntent(VaultTreeIntent.OnRowToggle(path(IDEAS)))
        viewModel.onIntent(VaultTreeIntent.OnRowClick(path(IDEAS)))

        assertEquals(
            listOf(
                setOf(path(IDEAS), path(WELCOME)),
                setOf(path(WELCOME)),
                setOf(path(IDEAS))
            ),
            listOf(both, left, viewModel.state.value.chosen)
        )
    }

    @Test
    fun `Shift+click chooses every row from the selected one`() = runTest(testDispatcher) {
        scanner.addNote(file(IDEAS))
        val viewModel = startedViewModel()
        val rows = viewModel.state.value.rows
            .map { it.path }

        // From a note, upward: a click on a folder would open it, adding rows.
        viewModel.onIntent(VaultTreeIntent.OnRowClick(rows.last()))
        viewModel.onIntent(VaultTreeIntent.OnRowExtend(rows.first()))

        assertEquals(
            rows.toSet(),
            viewModel.state.value.chosen
        )
    }

    @Test
    fun `the entries chosen are deleted together, asked once`() = runTest(testDispatcher) {
        scanner.addNote(file(IDEAS))
        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnRowClick(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnRowToggle(path(IDEAS)))

        viewModel.onIntent(
            VaultTreeIntent.OnDeleteRequest(path(WELCOME))
        )

        val asked = viewModel.state.value.pendingDelete
        viewModel.onIntent(VaultTreeIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(
            listOf(asked.toSet(), setOf(path(IDEAS), path(WELCOME))),
            listOf(trash.trashed.toSet(), asked.toSet())
        )
    }

    @Test
    fun `the entries chosen are dragged into a folder together, a note alone when it was not chosen`() =
        runTest(testDispatcher) {
            listOf(IDEAS, LOOSE).forEach { scanner.addNote(file(it)) }
            val viewModel = startedViewModel()

            viewModel.onIntent(VaultTreeIntent.OnRowClick(path(WELCOME)))
            viewModel.onIntent(VaultTreeIntent.OnRowToggle(path(IDEAS)))

            viewModel.onIntent(
                VaultTreeIntent.OnMoveInto(path(IDEAS), path(PROJECTS))
            )

            advanceUntilIdle()

            viewModel.onIntent(
                VaultTreeIntent.OnMoveInto(path(LOOSE), path(PROJECTS))
            )

            advanceUntilIdle()

            assertEquals(
                listOf(IDEAS, WELCOME, LOOSE).map {
                    path(it) to path("$PROJECTS/$it")
                },
                operations.moves.toList()
            )
        }

    @Test
    fun `a right click on one of the entries chosen keeps them, on another chooses it alone`() =
        runTest(testDispatcher) {
            scanner.addNote(file(IDEAS))
            val viewModel = startedViewModel()

            viewModel.onIntent(VaultTreeIntent.OnRowClick(path(WELCOME)))
            viewModel.onIntent(VaultTreeIntent.OnRowToggle(path(IDEAS)))
            viewModel.onIntent(VaultTreeIntent.OnRowSelect(path(WELCOME)))
            val kept = viewModel.state.value.chosen
            viewModel.onIntent(VaultTreeIntent.OnRowSelect(path(ROADMAP)))

            assertEquals(
                listOf(setOf(path(IDEAS), path(WELCOME)), setOf(path(ROADMAP))),
                listOf(kept, viewModel.state.value.chosen)
            )
        }

    // Code review of 2026-12-14: a chart deleted from its tab trashed every entry chosen in the tree, unasked.
    @Test
    fun `a deletion confirmed outside the tree is of that entry only, and leaves what is chosen`() =
        runTest(testDispatcher) {
            scanner.addNote(file(IDEAS))
            val viewModel = startedViewModel()

            viewModel.onIntent(VaultTreeIntent.OnRowClick(path(WELCOME)))
            viewModel.onIntent(VaultTreeIntent.OnRowToggle(path(IDEAS)))
            viewModel.onIntent(VaultTreeIntent.OnDelete(path(ROADMAP)))
            advanceUntilIdle()

            assertEquals(
                listOf(path(ROADMAP)) to setOf(path(IDEAS), path(WELCOME)),
                trash.trashed.toList() to viewModel.state.value.chosen
            )
        }

    // Code review of 2026-12-14: a chosen folder renamed was still chosen by its old path, and nothing was deleted.
    @Test
    fun `an entry chosen keeps being chosen after a rename, at its new path`() = runTest(testDispatcher) {
        scanner.addNote(file(IDEAS))
        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnRowClick(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnRowToggle(path(IDEAS)))

        // Renamed from the editor's title, as the tree is told.
        viewModel.onIntent(
            VaultTreeIntent.OnEntryRenamed(
                path(WELCOME),
                path("Hello.md"),
                null
            )
        )

        advanceUntilIdle()

        assertEquals(
            setOf(path(IDEAS), path("Hello.md")),
            viewModel.state.value.chosen
        )
    }

    private companion object {
        const val IDEAS = "Ideas.md"
        const val LOOSE = "Loose.md"
    }
}
