package app.notekea.tree.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.OkioNoteContentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.core.notes.data.refusingMoves
import app.notekea.core.notes.data.vaultPath
import app.notekea.core.notes.data.writeNote
import app.notekea.core.notes.domain.FakeNoteFileAttributes
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.core.notes.domain.NotesError
import app.notekea.tree.domain.FakeTrash
import app.notekea.tree.domain.TrashLocation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note saved while it, or its folder, moves or goes to the trash: it goes with the save's text, none left behind. */
@OptIn(ExperimentalCoroutinesApi::class)
class SavesAndMovesTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val disk = FakeFileSystem()
    private val locks = NoteLocks()
    private val operations = OkioNoteFileOperations(disk, dispatchers, locks)
    private val vaultTrash = VaultFolderTrash(disk, dispatchers, locks)

    private val systemTrash = SystemFirstTrash(
        { from ->
            disk.createDirectories(SYSTEM_TRASH)
            disk.atomicMove(from.toPath(), SYSTEM_TRASH / "Arepas.md")
            true
        },
        disk,
        vaultTrash,
        dispatchers,
        locks
    )

    // The disk refuses the save's last step once, so the save waits half done: whatever it wrote is about to land.
    private fun store() = OkioNoteContentStore(disk.refusingMoves(1), dispatchers, FakeNoteFileAttributes(), locks)

    private val changes: List<Pair<Path, suspend () -> Unit>> = listOf(
        vaultPath("Recipes/Reina.md") to {
            operations.move(VAULT, path(NOTE), path("Recipes/Reina.md"))
        },
        vaultPath("Kitchen/Arepas.md") to {
            operations.move(VAULT, path("Recipes"), path("Kitchen"))
        },
        vaultPath(".trash/Arepas.md") to {
            vaultTrash.moveToTrash(VAULT, path(NOTE))
        },
        vaultPath(".trash/Recipes/Arepas.md") to {
            vaultTrash.moveToTrash(VAULT, path("Recipes"))
        },
        SYSTEM_TRASH / "Arepas.md" to {
            systemTrash.moveToTrash(VAULT, path(NOTE))
        }
    )

    @Test
    fun `a note moved or trashed in the middle of its save goes with the new text`() = runTest(testDispatcher) {
        val left = changes.map { (target, change) ->
            disk.writeNote(NOTE, OLD)
            val save = launch { store().replace(VAULT, path(NOTE), OLD, NEW) }
            runCurrent()
            launch { change() }
            advanceUntilIdle()

            (save.isCompleted to disk.exists(vaultPath(NOTE))) to disk
                .read(target) { readUtf8() }
                .also { disk.deleteRecursively(target) }
        }

        assertEquals(changes.map { (true to false) to NEW }, left)
    }

    @Test
    fun `a save that comes after the move or the trash fails as missing and makes nothing`() = runTest(testDispatcher) {
        val outcomes = changes.map { (target, change) ->
            disk.writeNote(NOTE, OLD)
            val moved = launch { change() }
            val saved = async { store().replace(VAULT, path(NOTE), OLD, NEW) }
            moved.join()

            (saved.await() to disk.exists(vaultPath(NOTE))).also { disk.deleteRecursively(target) }
        }

        assertEquals(
            changes.map { Outcome.Failure(NotesError.EntryMissing(NOTE)) to false },
            outcomes
        )
    }

    @Test
    fun `other notes are saved while the system trash takes a note, and none while it takes a folder`() =
        runTest(testDispatcher) {
            disk.writeNote(NOTE, OLD)

            // While the system answers, seconds on a slow desktop, another note's save comes.
            val savedMeanwhile = listOf(path(NOTE), path("Recipes")).map { taken ->
                disk.writeNote(OTHER, OLD)
                var saved = false

                val trash = SystemFirstTrash(
                    {
                        val save = launch {
                            OkioNoteContentStore(disk, dispatchers, FakeNoteFileAttributes(), locks)
                                .replace(VAULT, path(OTHER), OLD, NEW)

                            saved = true
                        }

                        runCurrent()
                        saved.also { save.cancel() }
                    },
                    disk,
                    FakeTrash(),
                    dispatchers,
                    locks
                )

                trash.moveToTrash(VAULT, taken).valueOrNull() == TrashLocation.SYSTEM_TRASH
            }

            assertEquals(listOf(true, false), savedMeanwhile)
        }

    @Test
    fun `nothing is made while an entry moves, in what may be its new place`() = runTest(testDispatcher) {
        disk.createDirectories(vaultPath("Recipes"))
        val made = mutableListOf<Outcome<Unit, NotesError>>()

        val madeMeanwhile = locks.moving {
            launch { made += operations.createFile(VAULT, path(NOTE)) }
            launch { made += operations.createFolder(VAULT, path("Kitchen")) }
            advanceUntilIdle()
            made.size
        }

        advanceUntilIdle()
        assertEquals(0, madeMeanwhile)
        assertEquals(List(2) { Outcome.Success(Unit) }, made.toList())
    }

    private companion object {
        const val NOTE = "Recipes/Arepas.md"
        const val OTHER = "Recipes/Hogao.md"
        const val OLD = "# Arepas\n"
        const val NEW = "# Arepas\n\nServe them warm.\n"
        val SYSTEM_TRASH = vaultPath("../Trash").normalized()
    }
}
