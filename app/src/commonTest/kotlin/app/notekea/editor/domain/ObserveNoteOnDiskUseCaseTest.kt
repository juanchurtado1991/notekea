package app.notekea.editor.domain

import app.cash.turbine.test
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveNoteOnDiskUseCaseTest {
    private val scanner = FakeNoteScanner()
    private val observeNoteOnDisk = ObserveNoteOnDiskUseCase(scanner)

    @Test
    fun `a change to the file is reported once`() = runTest {
        scanner.addNote(file(NOTE))

        observeNoteOnDisk(vaultPath = VAULT, path = RelativePath(NOTE)).test {
            awaitItem()
            advanceTimeBy(THREE_POLLS_MILLIS)
            expectNoEvents()

            scanner.addNote(
                file(NOTE, 1L)
            )

            advanceTimeBy(THREE_POLLS_MILLIS)
            awaitItem()
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    // Deleted right as it opened, a note stayed open as if it were there until its next save.
    @Test
    fun `a file already gone when it starts being followed is reported`() = runTest {
        observeNoteOnDisk(vaultPath = VAULT, path = RelativePath(NOTE)).test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a file that disappears is reported, and so is its coming back`() = runTest {
        scanner.addNote(file(NOTE))

        observeNoteOnDisk(vaultPath = VAULT, path = RelativePath(NOTE)).test {
            awaitItem()
            scanner.files.remove(RelativePath(NOTE))
            advanceTimeBy(THREE_POLLS_MILLIS)
            awaitItem()
            expectNoEvents()

            scanner.addNote(
                file(NOTE, 2L)
            )

            advanceTimeBy(THREE_POLLS_MILLIS)
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
    }

    companion object {
        private const val NOTE = "Recipes/Arepas.md"
        private const val THREE_POLLS_MILLIS = 3_000L
    }
}
