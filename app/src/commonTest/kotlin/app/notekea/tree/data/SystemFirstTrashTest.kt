package app.notekea.tree.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.FakeTrash
import app.notekea.tree.domain.TrashLocation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

class SystemFirstTrashTest {
    private val testDispatcher = StandardTestDispatcher()
    private val vaultTrash = FakeTrash()
    private val systemTrashRequests = mutableListOf<String>()

    @Test
    fun `the system trash is used when it takes the entry`() = runTest(testDispatcher) {
        val outcome = trash(systemTrashAccepts = true).moveToTrash(VAULT, NOTE)

        assertEquals(
            Outcome.Success(TrashLocation.SYSTEM_TRASH),
            outcome
        )

        assertEquals(
            listOf(listOf("$VAULT/${NOTE.value}"), emptyList()),
            listOf(systemTrashRequests, vaultTrash.trashed.map { it.value })
        )
    }

    @Test
    fun `the vault trash folder takes over when the system trash refuses`() = runTest(
        testDispatcher
    ) {
        vaultTrash.outcome = Outcome.Failure(NotesError.EntryMissing(NOTE.value))

        val outcome = trash(systemTrashAccepts = false).moveToTrash(VAULT, NOTE)

        assertEquals(
            Outcome.Failure(NotesError.EntryMissing(NOTE.value)),
            outcome
        )

        assertEquals(listOf(NOTE), vaultTrash.trashed)
    }

    private fun trash(systemTrashAccepts: Boolean): SystemFirstTrash = SystemFirstTrash(
        { path ->
            systemTrashRequests += path
            systemTrashAccepts
        },
        FakeFileSystem(),
        vaultTrash,
        FakeAppDispatchers(testDispatcher),
        NoteLocks()
    )

    companion object {
        private const val VAULT = "/home/ana/Notes"
        private val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
