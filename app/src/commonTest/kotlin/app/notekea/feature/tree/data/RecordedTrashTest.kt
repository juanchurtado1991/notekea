package app.notekea.feature.tree.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.AppRemovals
import app.notekea.core.notes.domain.NotesError
import app.notekea.feature.tree.domain.files.FakeTrash
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.fakefilesystem.FakeFileSystem

class RecordedTrashTest {
    private val testDispatcher = StandardTestDispatcher()
    private val removals = AppRemovals(FakeFileSystem(), FakeAppDispatchers(testDispatcher))
    private val trash = FakeTrash()
    private val recorded = RecordedTrash(trash, removals)

    @Test
    fun `what goes to the trash is remembered, and what could not is not`() = runTest(testDispatcher) {
        removals.follow(VAULT)
        recorded.moveToTrash(VAULT, TRIPS)
        trash.outcome = Outcome.Failure(NotesError.OperationFailed("Home.md"))
        recorded.moveToTrash(VAULT, RelativePath("Home.md"))

        assertEquals(listOf(TRIPS), removals.of(VAULT).map { it.path })
    }

    private companion object {
        const val VAULT = "/vaults/Notes"
        val TRIPS = RelativePath("Trips")
    }
}
