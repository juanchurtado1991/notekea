package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the chat moves and trashes, done on the disk with its links and bookmarks, is followed by the tree alone. */
@OptIn(ExperimentalCoroutinesApi::class)
class TreeFollowsChatTest : VaultTreeViewModelTestBase() {
    @Test
    fun `a folder the chat renames stays open and selected, and its new path is the one saved`() =
        runTest(testDispatcher) {
            val viewModel = startedViewModel()
            val effects = mutableListOf<VaultTreeEffect>()
            backgroundScope.launch { viewModel.effects.collect { effects += it } }
            viewModel.onIntent(VaultTreeIntent.OnChevronClick(path(PROJECTS)))
            viewModel.onIntent(VaultTreeIntent.OnRowSelect(path(PROJECTS)))

            viewModel.onIntent(VaultTreeIntent.OnMovedByChat(path(PROJECTS), path("Work")))
            advanceUntilIdle()
            runCurrent()
            val state = viewModel.state.value

            assertEquals(
                listOf(path("Work"), setOf(path("Work")), setOf(path("Work")), true, emptyList<VaultTreeEffect>()),
                listOf(
                    state.selectedPath,
                    state.preferences.expandedFolders,
                    preferences.read(VAULT).expandedFolders,
                    path("Work/Roadmap.md") in state.rows.map { it.path },
                    effects
                )
            )
        }

    @Test
    fun `a folder the chat trashes leaves the tree and the open folders`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnChevronClick(path(PROJECTS)))

        viewModel.onIntent(VaultTreeIntent.OnTrashedByChat(path(PROJECTS)))
        advanceUntilIdle()

        assertEquals(
            listOf(emptySet(), listOf(path(WELCOME))),
            listOf(
                viewModel.state.value.preferences.expandedFolders,
                viewModel.state.value.rows
                    .map { it.path }
            )
        )
    }
}
