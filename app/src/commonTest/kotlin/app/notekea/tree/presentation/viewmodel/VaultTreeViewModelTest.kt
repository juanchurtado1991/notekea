package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.presentation.effectsOf
import app.notekea.tree.domain.TreePreferences
import app.notekea.tree.domain.TreeRow
import app.notekea.tree.domain.TreeSort
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.RenameDraft
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class VaultTreeViewModelTest : VaultTreeViewModelTestBase() {
    @Test
    fun `the vault opens with its folders as they were left`() = runTest(testDispatcher) {
        preferences.stored = TreePreferences(
            setOf(path(PROJECTS)),
            TreeSort.MODIFIED
        )

        val state = startedViewModel().state.value

        assertEquals(
            listOf(PROJECTS, ROADMAP, WELCOME),
            state.rows.map { it.path.value }
        )

        assertEquals(
            false to TreeSort.MODIFIED,
            state.isLoading to state.preferences.sort
        )

        assertEquals(emptyList(), preferences.saved)
    }

    // The review of the word lists: with days named in words, the calendars of every language took a second to be read.
    @Test
    fun `the vault opens without waiting for the language of its days`() = runTest(testDispatcher) {
        val ready = CompletableDeferred<Unit>()
        vaultSettings.dailyNotesReady = ready
        vaultSettings.dailyNotes = DailyNoteSettings("Journal", "YYYY-MM-DD", null)
        val viewModel = startedViewModel()
        val waiting = viewModel.state.value

        ready.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            Triple(listOf(PROJECTS, WELCOME), "", "Journal"),
            Triple(waiting.rows.map { it.path.value }, waiting.dailyFolder, viewModel.state.value.dailyFolder)
        )
    }

    @Test
    fun `opening a folder is remembered`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnRowClick(path(PROJECTS)))
        advanceUntilIdle()

        assertEquals(
            listOf(
                TreePreferences(setOf(path(PROJECTS)), TreeSort.NAME)
            ),
            preferences.saved
        )

        assertTrue(
            viewModel.state.value.rows.any {
                it is TreeRow.Note && it.path == path(ROADMAP)
            }
        )
    }

    @Test
    fun `a vault that cannot be read shows the error until a retry succeeds`() = runTest(testDispatcher) {
        scanner.failure = NotesError.PermissionDenied(VAULT)
        val viewModel = startedViewModel()
        val failed = viewModel.state.value

        scanner.failure = null
        viewModel.onIntent(VaultTreeIntent.OnRetryClick)
        advanceUntilIdle()

        assertEquals(
            NotesError.PermissionDenied(VAULT),
            failed.loadError
        )

        assertEquals(
            null to 2,
            viewModel.state.value.loadError to viewModel.state.value.rows.size
        )
    }

    @Test
    fun `a new note goes to the selected folder and opens for renaming`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnRowClick(path(ROADMAP)))

        viewModel.onIntent(VaultTreeIntent.OnNewNoteClick(UNTITLED))
        advanceUntilIdle()

        assertEquals(
            RenameDraft(path("$PROJECTS/Untitled.md"), UNTITLED),
            viewModel.state.value.renaming
        )

        assertTrue(path("$PROJECTS/Untitled.md") in operations.existing)
    }

    @Test
    fun `bookmarks are toggled and reordered, kept for the vault, and come back with it`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()

        listOf(WELCOME, PROJECTS, ROADMAP, WELCOME, WELCOME).forEach {
            viewModel.onIntent(BookmarkIntent.OnToggle(path(it)))
        }

        viewModel.onIntent(
            BookmarkIntent.OnMove(2, 0)
        )

        advanceUntilIdle()

        assertEquals(
            listOf(WELCOME, PROJECTS, ROADMAP).map(::path) to
                listOf(WELCOME, PROJECTS, ROADMAP).map(::path),
            viewModel.state.value.bookmarks.paths to startedViewModel()
                .state
                .value
                .bookmarks
                .paths
        )
    }

    @Test
    fun `clearing the selection sends a new folder to the vault root`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnRowClick(path(ROADMAP)))
        viewModel.onIntent(VaultTreeIntent.OnSelectionClear)
        viewModel.onIntent(VaultTreeIntent.OnNewFolderClick(UNTITLED))
        advanceUntilIdle()
        assertTrue(path(UNTITLED) in operations.existing)
    }

    @Test
    fun `choosing a sort reorders the notes and is remembered`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnSortChange(TreeSort.MODIFIED))
        viewModel.onIntent(VaultTreeIntent.OnSortChange(TreeSort.MODIFIED))
        advanceUntilIdle()

        val modified = TreePreferences(emptySet(), TreeSort.MODIFIED)

        assertEquals(
            TreeSort.MODIFIED to listOf(modified),
            viewModel.state.value.preferences.sort to preferences.saved
        )
    }

    // The Auto-Test's 1.4-03, now and then: Notekea closed right after sorting came back sorted by name.
    @Test
    fun `closing waits for the sort just chosen to be saved`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        val closed = CompletableDeferred<Unit>()
        preferences.gate.close()

        viewModel.onIntent(VaultTreeIntent.OnSortChange(TreeSort.MODIFIED))
        viewModel.onIntent(VaultTreeIntent.OnFlushRequest(closed))
        advanceUntilIdle()
        val whileSaving = closed.isCompleted
        preferences.gate.open()
        closed.await()

        assertEquals(
            false to TreeSort.MODIFIED,
            whileSaving to preferences.stored.sort
        )
    }

    @Test
    fun `the sidebar can be hidden and resized within bounds, and both are remembered`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnSidebarToggle)
        viewModel.onIntent(VaultTreeIntent.OnSidebarResize(120))
        advanceUntilIdle()

        assertEquals(
            TreePreferences(
                emptySet(),
                TreeSort.NAME,
                TreePreferences.MIN_SIDEBAR_WIDTH_DP,
                true
            ),
            preferences.saved.last()
        )
    }

    @Test
    fun `the sidebar asked to show opens when hidden and stays when open`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnSidebarShow)
        val whenOpen = viewModel.state.value.preferences.isSidebarCollapsed
        viewModel.onIntent(VaultTreeIntent.OnSidebarToggle)
        viewModel.onIntent(VaultTreeIntent.OnSidebarShow)

        assertEquals(false to false, whenOpen to viewModel.state.value.preferences.isSidebarCollapsed)
    }

    @Test
    fun `preferences are saved in order, so a slow save never lands over a newer one`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        preferences.gate.close()

        listOf(300, 310, 320).forEach {
            viewModel.onIntent(VaultTreeIntent.OnSidebarResize(it))
            runCurrent()
        }

        preferences.gate.open()
        advanceUntilIdle()

        // The one being written, then only the last: the one between was already old.
        assertEquals(
            listOf(300, 320),
            preferences.saved.map { it.sidebarWidthDp }
        )
    }

    @Test
    fun `keyboard moves select rows in order`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnSelectNext)
        viewModel.onIntent(VaultTreeIntent.OnExpandSelected)
        viewModel.onIntent(VaultTreeIntent.OnExpandSelected)
        advanceUntilIdle()
        assertEquals(path(ROADMAP), viewModel.state.value.selectedPath)
    }

    @Test
    fun `an unexpected failure ends loading with the generic error`() = runTest(testDispatcher) {
        preferences.failure = IllegalStateException(BUG)

        val state = startedViewModel().state.value

        assertEquals(
            false to true,
            state.isLoading to state.hasUnexpectedError
        )
    }

    @Test
    fun `a click, Mod+click or Enter opens a note, file or folder in a tab, arrows only select`() =
        runTest(testDispatcher) {
            scanner.addAttachment(file(PLATE))
            scanner.addNote(file(WELCOME))
            val viewModel = startedViewModel()
            val effects = effectsOf(viewModel)

            viewModel.onIntent(VaultTreeIntent.OnRowClick(path(PLATE)))
            viewModel.onIntent(VaultTreeIntent.OnRowClick(path("attachments")))

            viewModel.onIntent(
                VaultTreeIntent.OnRowClick(path(WELCOME), true)
            )

            viewModel.onIntent(VaultTreeIntent.OnSelectPrevious)
            viewModel.onIntent(VaultTreeIntent.OnOpenSelected)
            advanceUntilIdle()

            assertEquals(
                listOf<VaultTreeEffect>(
                    VaultTreeEffect.OpenEntry(path(PLATE)),
                    VaultTreeEffect.OpenEntry(path("attachments")),
                    VaultTreeEffect.OpenEntry(path(WELCOME), true),
                    VaultTreeEffect.OpenEntry(viewModel.state.value.selectedPath!!)
                ),
                effects.toList()
            )
        }

    @Test
    fun `expand all opens every folder and collapse all closes them, both remembered`() = runTest(testDispatcher) {
        listOf("Projects/Garden/Tomato plan.md", "Recipes/Arepas.md").forEach {
            scanner.addNote(file(it))
        }

        val viewModel = startedViewModel()

        viewModel.onIntent(VaultTreeIntent.OnExpandAll)
        advanceUntilIdle()

        val expanded = viewModel.state.value.preferences.expandedFolders to preferences
            .saved
            .lastOrNull()
            ?.expandedFolders

        viewModel.onIntent(VaultTreeIntent.OnCollapseAll)
        advanceUntilIdle()

        val all = setOf(path("Projects"), path("Projects/Garden"), path("Recipes"))

        assertEquals(
            (all to all) to (emptySet<RelativePath>() to emptySet<RelativePath>()),
            expanded to (
                viewModel.state.value.preferences.expandedFolders to preferences
                    .saved
                    .lastOrNull()
                    ?.expandedFolders
            )
        )
    }
}
