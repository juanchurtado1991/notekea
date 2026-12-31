package app.notekea.shell.data.chat

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.DonePlan
import app.notekea.shell.data.ChatRunnerFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class VaultActionRunnerBrokenTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store

    private suspend fun runBoth(atTheLast: () -> Unit): Outcome<DonePlan, ActionProblem> {
        store.texts += mapOf(HOME to "# Home\n", LAST to "# Last\n")
        store.onRead = { if (store.reads.last() == LAST) atTheLast() }

        return fixture.run(
            listOf(entry(HOME.value), entry(LAST.value)),
            ActionStep(ActionKind.APPEND_TEXT, listOf(HOME), text = "More."),
            ActionStep(ActionKind.APPEND_TEXT, listOf(LAST), text = "More.")
        )
    }

    @Test
    fun `a plan that breaks and is taken back says nothing was changed`() = runTest {
        val broken = runBoth { error("the disk is gone") }

        assertEquals(
            listOf<Any?>(Outcome.Failure(ActionProblem.Broken), "# Home\n"),
            listOf(broken, store.texts[HOME])
        )
    }

    @Test
    fun `a plan that breaks or fails, and cannot be taken back, names what stayed`() = runTest {
        val broken = runBoth {
            store.texts[HOME] = "$DONE\nMine."
            error("the disk is gone")
        }

        val failed = runBoth {
            store.texts[HOME] = "$DONE\nMine."
            store.refused += LAST
        }

        fun stayed(reason: ActionProblem) =
            Outcome.Failure(ActionProblem.PartStayed(listOf("Work/Home"), emptyList(), reason))

        assertEquals(
            listOf<Any?>(stayed(ActionProblem.Broken), stayed(ActionProblem.NotWritten("Last")), "$DONE\nMine."),
            listOf(broken, failed, store.texts[HOME])
        )
    }

    @Test
    fun `what breaks as the plan is taken back is said to stay, whatever broke`() = runTest {
        val broken = runBoth {
            store.onRead = { throw NotImplementedError() }
            error("the disk is gone")
        }

        assertEquals(
            Outcome.Failure(ActionProblem.PartStayed(listOf("Work/Home"), emptyList(), ActionProblem.Broken)),
            broken
        )
    }

    @Test
    fun `a note already in the trash is said to be there`() = runTest {
        fixture.holding(mapOf(HOME to "# Home\n", LAST to "# Last\n"))
        fixture.trash.refused += LAST

        val failed = fixture.run(
            listOf(entry(HOME.value), entry(LAST.value)),
            ActionStep(ActionKind.TRASH, listOf(HOME, LAST))
        )

        val refused = ActionProblem.NotTrashed("Last.md")

        assertEquals(
            Outcome.Failure(ActionProblem.PartStayed(emptyList(), listOf("Work/Home"), refused)),
            failed
        )
    }

    @Test
    fun `a note that cannot be moved, renamed or written says so, not that it or its folder is missing`() = runTest {
        fixture.holding(mapOf(LAST to "# Last\n"))
        fixture.operations.failure = NotesError.OperationFailed(LAST.value)
        store.refused += RelativePath("Plan.md")
        val archive = RelativePath("Archive")
        fixture.operations.existing += archive

        assertEquals(
            listOf(
                ActionProblem.NotWritten("Last"),
                ActionProblem.NotWritten("Last"),
                ActionProblem.NotMade("Plan"),
                ActionProblem.NotMade("Last")
            ).map { Outcome.Failure(it) },
            listOf(
                ActionStep(ActionKind.MOVE, listOf(LAST), target = archive),
                ActionStep(ActionKind.RENAME, listOf(LAST), title = "First"),
                ActionStep(ActionKind.CREATE_NOTE, title = "Plan"),
                ActionStep(ActionKind.APPEND_TEXT, text = "More.")
            ).map { fixture.run(listOf(entry(LAST.value)), it) }
        )
    }

    @Test
    fun `a rename that breaks at the links is taken back`() = runTest {
        fixture.holding(mapOf(HOME to "# Home\n", LAST to "See [[Home]].\n"))
        var isWhole = true

        store.onRead = {
            val isAtTheLinks = isWhole && store.reads.last() == LAST

            if (isAtTheLinks) {
                isWhole = false
                error("the disk is gone")
            }
        }

        val broken = fixture.run(
            listOf(entry(HOME.value), entry(LAST.value)),
            ActionStep(ActionKind.RENAME, listOf(HOME), title = "House")
        )

        assertEquals(
            listOf<Any?>(Outcome.Failure(ActionProblem.Broken), setOf(HOME, LAST)),
            listOf(broken, store.texts.keys.toSet())
        )
    }

    private companion object {
        val HOME = RelativePath("Work/Home.md")
        val LAST = RelativePath("Last.md")
        const val DONE = "# Home\n\nMore.\n"
    }
}
