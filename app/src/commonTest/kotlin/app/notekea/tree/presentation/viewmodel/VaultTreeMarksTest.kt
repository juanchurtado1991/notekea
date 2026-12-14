package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

/** Several entries chosen in the tree with Mod+click and Shift+click, and acted on together. */
@OptIn(ExperimentalCoroutinesApi::class)
class VaultTreeMarksTest : VaultTreeViewModelTestBase() {
    @Test
    fun `Mod+click chooses one more or leaves it out, and a plain click chooses one again`() =
        runTreeTest {
            scanner.addNote(file = file(path = IDEAS))
            val viewModel = startedViewModel()

            viewModel.onIntent(intent = VaultTreeIntent.OnRowClick(path = path(IDEAS)))
            viewModel.onIntent(intent = VaultTreeIntent.OnRowToggle(path = path(WELCOME)))
            val both = viewModel.state.value.chosen
            viewModel.onIntent(intent = VaultTreeIntent.OnRowToggle(path = path(IDEAS)))
            val left = viewModel.state.value.chosen
            viewModel.onIntent(intent = VaultTreeIntent.OnRowToggle(path = path(IDEAS)))
            viewModel.onIntent(intent = VaultTreeIntent.OnRowClick(path = path(IDEAS)))

            assertEquals(
                expected = listOf(
                    setOf(path(IDEAS), path(WELCOME)),
                    setOf(path(WELCOME)),
                    setOf(path(IDEAS))
                ),
                actual = listOf(both, left, viewModel.state.value.chosen)
            )
        }

    @Test
    fun `Shift+click chooses every row from the selected one`() = runTreeTest {
        scanner.addNote(file = file(path = IDEAS))
        val viewModel = startedViewModel()
        val rows = viewModel.state.value.rows.map { it.path }

        // From a note, upward: a click on a folder would open it, adding rows.
        viewModel.onIntent(intent = VaultTreeIntent.OnRowClick(path = rows.last()))
        viewModel.onIntent(intent = VaultTreeIntent.OnRowExtend(path = rows.first()))

        assertEquals(
            expected = rows.toSet(),
            actual = viewModel.state.value.chosen
        )
    }

    @Test
    fun `the entries chosen are deleted together, asked once`() = runTreeTest {
        scanner.addNote(file = file(path = IDEAS))
        val viewModel = startedViewModel()

        viewModel.onIntent(intent = VaultTreeIntent.OnRowClick(path = path(WELCOME)))
        viewModel.onIntent(intent = VaultTreeIntent.OnRowToggle(path = path(IDEAS)))

        viewModel.onIntent(
            intent = VaultTreeIntent.OnDeleteRequest(path = path(WELCOME), isWithChosen = true)
        )

        val asked = viewModel.state.value.pendingDelete
        viewModel.onIntent(intent = VaultTreeIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(
            expected = listOf(asked.toSet(), setOf(path(IDEAS), path(WELCOME))),
            actual = listOf(trash.trashed.toSet(), asked.toSet())
        )
    }

    @Test
    fun `the entries chosen are dragged into a folder together, a note alone when it was not chosen`() =
        runTreeTest {
            listOf(IDEAS, LOOSE).forEach { scanner.addNote(file = file(path = it)) }
            val viewModel = startedViewModel()

            viewModel.onIntent(intent = VaultTreeIntent.OnRowClick(path = path(WELCOME)))
            viewModel.onIntent(intent = VaultTreeIntent.OnRowToggle(path = path(IDEAS)))

            viewModel.onIntent(
                intent = VaultTreeIntent.OnMoveInto(path = path(IDEAS), folder = path(PROJECTS))
            )

            advanceUntilIdle()

            viewModel.onIntent(
                intent = VaultTreeIntent.OnMoveInto(path = path(LOOSE), folder = path(PROJECTS))
            )

            advanceUntilIdle()

            assertEquals(
                expected = listOf(IDEAS, WELCOME, LOOSE).map {
                    path(it) to path("$PROJECTS/$it")
                },
                actual = operations.moves.toList()
            )
        }

    @Test
    fun `a right click on one of the entries chosen keeps them, on another chooses it alone`() =
        runTreeTest {
            scanner.addNote(file = file(path = IDEAS))
            val viewModel = startedViewModel()

            viewModel.onIntent(intent = VaultTreeIntent.OnRowClick(path = path(WELCOME)))
            viewModel.onIntent(intent = VaultTreeIntent.OnRowToggle(path = path(IDEAS)))
            viewModel.onIntent(intent = VaultTreeIntent.OnRowSelect(path = path(WELCOME)))
            val kept = viewModel.state.value.chosen
            viewModel.onIntent(intent = VaultTreeIntent.OnRowSelect(path = path(ROADMAP)))

            assertEquals(
                expected = listOf(setOf(path(IDEAS), path(WELCOME)), setOf(path(ROADMAP))),
                actual = listOf(kept, viewModel.state.value.chosen)
            )
        }

    // Code review of 2026-12-14: a chart deleted from its tab trashed every entry chosen in the tree, unasked.
    @Test
    fun `a deletion asked outside the tree is of that entry only, the tree's own of every entry chosen`() =
        runTreeTest {
            scanner.addNote(file = file(path = IDEAS))
            val viewModel = startedViewModel()

            viewModel.onIntent(intent = VaultTreeIntent.OnRowClick(path = path(WELCOME)))
            viewModel.onIntent(intent = VaultTreeIntent.OnRowToggle(path = path(IDEAS)))
            viewModel.onIntent(intent = VaultTreeIntent.OnDeleteRequest(path = path(WELCOME)))
            val outside = viewModel.state.value.pendingDelete

            viewModel.onIntent(
                intent = VaultTreeIntent.OnDeleteRequest(path = path(WELCOME), isWithChosen = true)
            )

            assertEquals(
                expected = listOf(listOf(path(WELCOME)), listOf(path(IDEAS), path(WELCOME))),
                actual = listOf(outside, viewModel.state.value.pendingDelete)
            )
        }

    // Code review of 2026-12-14: a chosen folder renamed was still chosen by its old path, and nothing was deleted.
    @Test
    fun `an entry chosen keeps being chosen after a rename, at its new path`() = runTreeTest {
        scanner.addNote(file = file(path = IDEAS))
        val viewModel = startedViewModel()

        viewModel.onIntent(intent = VaultTreeIntent.OnRowClick(path = path(WELCOME)))
        viewModel.onIntent(intent = VaultTreeIntent.OnRowToggle(path = path(IDEAS)))

        // Renamed from the editor's title, as the tree is told.
        viewModel.onIntent(
            intent = VaultTreeIntent.OnEntryRenamed(
                from = path(WELCOME),
                to = path("Hello.md"),
                links = null
            )
        )

        advanceUntilIdle()

        assertEquals(
            expected = setOf(path(IDEAS), path("Hello.md")),
            actual = viewModel.state.value.chosen
        )
    }

    private companion object {
        const val IDEAS = "Ideas.md"
        const val LOOSE = "Loose.md"
    }
}
