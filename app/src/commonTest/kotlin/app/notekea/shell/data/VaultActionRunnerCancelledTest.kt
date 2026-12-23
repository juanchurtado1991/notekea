package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A plan cancelled in the middle of a step, as when its vault closes: the step ends, then the plan is taken back. */
@OptIn(ExperimentalCoroutinesApi::class)
class VaultActionRunnerCancelledTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store

    private val before = mapOf(
        IDEAS to "# Ideas\n",
        HOME to "See [[Ideas]].\n"
    )

    @Test
    fun `a rename cancelled while its links are updated is taken back whole`() = runTest {
        cancelledInItsLinks(
            ActionStep(ActionKind.RENAME, listOf(IDEAS), title = "Plans"),
            ActionStep(ActionKind.CREATE_NOTE, title = "Next")
        )

        assertEquals(before, store.texts)
    }

    @Test
    fun `a move cancelled while its links are updated is taken back whole`() = runTest {
        cancelledInItsLinks(
            ActionStep(ActionKind.MOVE, listOf(IDEAS), target = RelativePath("Archive")),
            ActionStep(ActionKind.CREATE_NOTE, title = "Next")
        )

        assertEquals(before, store.texts)
    }

    @Test
    fun `an undo cancelled in the middle still takes back the whole plan`() = runTest {
        fixture.holding(before)

        val done = fixture.run(
            before.keys.map { entry(it.value) },
            ActionStep(ActionKind.APPEND_TEXT, listOf(HOME), text = "More."),
            ActionStep(ActionKind.RENAME, listOf(IDEAS), title = "Plans")
        ) as Outcome.Success

        val undoing = async { fixture.undo(done) }
        cancelledAtTheDisk { undoing.cancel() }
        undoing.join()

        assertEquals(before, store.texts)
    }

    private suspend fun TestScope.cancelledInItsLinks(vararg steps: ActionStep) {
        fixture.holding(before)
        val running = async { fixture.run(before.keys.map { entry(it.value) }, *steps) }
        cancelledAtTheDisk { running.cancel() }
        running.join()
    }

    // The entry is moved already, and the notes that link to it wait to be read.
    private fun TestScope.cancelledAtTheDisk(cancel: () -> Unit) {
        val disk = CompletableDeferred<Unit>()
        store.readGate = disk
        runCurrent()
        check(fixture.operations.moves.isNotEmpty())
        cancel()
        disk.complete(Unit)
    }

    private companion object {
        val IDEAS = RelativePath("Ideas.md")
        val HOME = RelativePath("Home.md")
    }
}
