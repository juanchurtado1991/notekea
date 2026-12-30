package app.notekea.core.notes.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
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
    private val removals = AppRemovals(disk, dispatchers)
    private val moves = RecordedMoves(OkioNoteFileOperations(disk, dispatchers, NoteLocks()), removals)

    @Test
    fun `what is moved is remembered until it is forgotten, and what fails is not`() = runTest(testDispatcher) {
        syncing()
        moves.move(VAULT, PLAN, RelativePath("Boat.md"))
        moves.move(VAULT, RelativePath("Missing.md"), RelativePath("Other.md"))
        val remembered = remembered()

        removals.forget(removals.of(VAULT))

        assertEquals(listOf(PLAN) to emptyList(), remembered to remembered())
    }

    @Test
    fun `what goes while a commit is made is still remembered after it`() = runTest(testDispatcher) {
        syncing()
        moves.move(VAULT, PLAN, RelativePath("Boat.md"))
        val readByTheCommit = removals.of(VAULT)
        moves.move(VAULT, RelativePath("Boat.md"), PLAN)

        removals.forget(readByTheCommit)

        assertEquals(listOf(RelativePath("Boat.md")), remembered())
    }

    @Test
    fun `what is being removed is known before it goes, and a commit made meanwhile does not forget it`() =
        runTest(testDispatcher) {
            syncing()
            var known = emptyList<RelativePath>()

            removals.recording(VAULT, PLAN) {
                known = remembered()
                removals.forget(removals.of(VAULT))
                Outcome.Success(Unit)
            }

            assertEquals(listOf(PLAN) to listOf(PLAN), known to remembered())
        }

    @Test
    fun `nothing is written in a repository Notekea does not sync, nor once it stops`() = runTest(testDispatcher) {
        disk.createDirectories("$VAULT/.git".toPath())
        removals.recording(VAULT, PLAN) { Outcome.Success(Unit) }
        val never = disk.list("$VAULT/.git".toPath())
        removals.follow(VAULT)
        removals.recording(VAULT, PLAN) { Outcome.Success(Unit) }

        removals.unfollow(VAULT)
        removals.recording(VAULT, PLAN) { Outcome.Success(Unit) }

        assertEquals(emptyList<Any>() to emptyList(), never to disk.list("$VAULT/.git".toPath()))
    }

    private fun syncing() {
        disk.createDirectories("$VAULT/.git".toPath())
        disk.write("$VAULT/Plan.md".toPath()) { writeUtf8("# Plan") }
        removals.follow(VAULT)
    }

    private fun remembered(): List<RelativePath> = removals.of(VAULT).map { it.path }

    private companion object {
        const val VAULT = "/vaults/Notes"
        val PLAN = RelativePath("Plan.md")
    }
}
