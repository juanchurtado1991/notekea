package app.notekea.feature.tree.presentation.viewmodel

import androidx.lifecycle.ViewModelStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.files.NoteFixtures.path
import app.notekea.feature.tree.domain.watch.VaultChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class VaultTreeNoteTextsTest : VaultTreeViewModelTestBase() {
    private val notes = listOf(entry(WELCOME), entry(ROADMAP))

    @Test
    fun `a note deleted from the vault is dropped, the others stay`() = runTest(testDispatcher) {
        startedViewModel()
        noteTextCache.textsOf(VAULT, notes)

        scanner.files.remove(path(WELCOME))
        watcher.emit(VaultChange.Deleted(path(WELCOME)))
        advanceUntilIdle()
        noteTextCache.textsOf(VAULT, notes)

        assertEquals(listOf(WELCOME, ROADMAP, WELCOME).map { path(it) }, contents.reads)
    }

    @Test
    fun `closing the vault lets every text go`() = runTest(testDispatcher) {
        val store = ViewModelStore().apply { put("tree", startedViewModel()) }
        noteTextCache.textsOf(VAULT, notes)

        store.clear()
        noteTextCache.textsOf(VAULT, notes)

        assertEquals(listOf(WELCOME, ROADMAP, WELCOME, ROADMAP).map { path(it) }, contents.reads)
    }
}
