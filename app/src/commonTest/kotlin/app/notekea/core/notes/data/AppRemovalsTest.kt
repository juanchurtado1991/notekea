package app.notekea.core.notes.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.feature.tree.data.RecordedTrash
import app.notekea.feature.tree.domain.files.FakeTrash
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

class AppRemovalsTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val disk = FakeFileSystem()
    private val removals = AppRemovals(disk)

    @Test
    fun `what is moved or put in the trash is remembered until it is forgotten, and what fails is not`() =
        runTest(testDispatcher) {
            disk.createDirectories("$VAULT/.git".toPath())
            disk.write("$VAULT/Plan.md".toPath()) { writeUtf8("# Plan") }
            val moves = RecordedMoves(OkioNoteFileOperations(disk, dispatchers, NoteLocks()), removals, dispatchers)
            val trash = FakeTrash()
            val recorded = RecordedTrash(trash, removals, dispatchers)

            moves.move(VAULT, RelativePath("Plan.md"), RelativePath("Boat.md"))
            moves.move(VAULT, RelativePath("Missing.md"), RelativePath("Other.md"))
            recorded.moveToTrash(VAULT, RelativePath("Trips"))
            trash.outcome = Outcome.Failure(NotesError.OperationFailed("Home.md"))
            recorded.moveToTrash(VAULT, RelativePath("Home.md"))
            val remembered = removals.of(VAULT)
            removals.forget(VAULT)

            assertEquals(
                setOf(RelativePath("Plan.md"), RelativePath("Trips")) to emptySet(),
                remembered to removals.of(VAULT)
            )
        }

    @Test
    fun `a vault without a repository gets no file of it`() {
        disk.createDirectories(VAULT.toPath())

        removals.add(VAULT, RelativePath("Plan.md"))

        assertEquals(emptyList(), disk.list(VAULT.toPath()))
    }

    private companion object {
        const val VAULT = "/vaults/Notes"
    }
}
