package app.notekea.feature.tree.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.NotesError
import app.notekea.feature.tree.domain.files.FakeTrash
import app.notekea.feature.tree.domain.files.TrashLocation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

class SystemFirstTrashTest {
    private val testDispatcher = StandardTestDispatcher()
    private val vaultTrash = FakeTrash()
    private val systemTrashRequests = mutableListOf<String>()

    @Test
    fun `the system trash is used when it takes the entry`() = runTest(testDispatcher) {
        val outcome = trash(systemTrashAccepts = true).moveToTrash(VAULT, NOTE)

        assertEquals(Outcome.Success(TrashLocation.SYSTEM_TRASH), outcome)

        assertEquals(
            listOf(listOf("$VAULT/${NOTE.value}"), emptyList()),
            listOf(systemTrashRequests, vaultTrash.trashed.map { it.value })
        )
    }

    @Test
    fun `the vault trash folder takes over when the system trash refuses`() = runTest(testDispatcher) {
        vaultTrash.outcome = Outcome.Failure(NotesError.EntryMissing(NOTE.value))

        val outcome = trash(systemTrashAccepts = false).moveToTrash(VAULT, NOTE)

        assertEquals(Outcome.Failure(NotesError.EntryMissing(NOTE.value)), outcome)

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

    @Test
    fun `an entry the system trash took before it was given up on is in the system trash`() = runTest(testDispatcher) {
        val disk = FakeFileSystem()
        val note = VAULT.toPath() / NOTE.value
        note.parent?.let { disk.createDirectories(it) }
        disk.write(note) { writeUtf8("Arepas") }

        val slow = SystemFirstTrash(
            {
                disk.delete(note)
                false
            },
            disk,
            vaultTrash,
            FakeAppDispatchers(testDispatcher),
            NoteLocks()
        )

        val outcome = slow.moveToTrash(VAULT, NOTE)

        assertEquals(
            listOf<Any>(Outcome.Success(TrashLocation.SYSTEM_TRASH), emptyList<RelativePath>()),
            listOf(outcome, vaultTrash.trashed)
        )
    }

    companion object {
        private const val VAULT = "/home/ana/Notes"
        private val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
