package app.notekea.editor.domain

import app.cash.turbine.test
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveNoteOnDiskUseCaseTest {
    private val scanner = FakeNoteScanner()
    private val store = FakeNoteContentStore()
    private val observeNoteOnDisk = ObserveNoteOnDiskUseCase(
        scanner,
        store
    )

    @Test
    fun `a change to the file is reported with its new text, once`() = runTest {
        scanner.addNote(file(NOTE))
        store.texts[RelativePath(NOTE)] = "Before"

        observeNoteOnDisk(vaultPath = VAULT, path = RelativePath(NOTE)).test {
            advanceTimeBy(THREE_POLLS_MILLIS)
            expectNoEvents()

            scanner.addNote(
                file(NOTE, 1L)
            )

            store.texts[RelativePath(NOTE)] = "After"
            advanceTimeBy(THREE_POLLS_MILLIS)

            assertEquals(
                NoteDiskChange.Changed("After"),
                awaitItem()
            )

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a file that disappears is reported as deleted, and coming back as changed`() = runTest {
        scanner.addNote(file(NOTE))
        store.texts[RelativePath(NOTE)] = "Text"

        observeNoteOnDisk(vaultPath = VAULT, path = RelativePath(NOTE)).test {
            scanner.files.remove(RelativePath(NOTE))
            advanceTimeBy(THREE_POLLS_MILLIS)
            val deleted = awaitItem()

            scanner.addNote(
                file(NOTE, 2L)
            )

            advanceTimeBy(THREE_POLLS_MILLIS)

            assertEquals(
                listOf(NoteDiskChange.Deleted, NoteDiskChange.Changed("Text")),
                listOf(deleted, awaitItem())
            )

            cancelAndIgnoreRemainingEvents()
        }
    }

    companion object {
        private const val NOTE = "Recipes/Arepas.md"
        private const val THREE_POLLS_MILLIS = 3_000L
    }
}
