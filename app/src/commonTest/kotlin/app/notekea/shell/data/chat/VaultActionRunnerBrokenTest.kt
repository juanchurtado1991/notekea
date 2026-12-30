package app.notekea.shell.data.chat

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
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

        val stayed = Outcome.Failure(ActionProblem.PartStayed(listOf("Work/Home")))
        assertEquals(listOf<Any?>(stayed, stayed, "$DONE\nMine."), listOf(broken, failed, store.texts[HOME]))
    }

    private companion object {
        val HOME = RelativePath("Work/Home.md")
        val LAST = RelativePath("Last.md")
        const val DONE = "# Home\n\nMore.\n"
    }
}
