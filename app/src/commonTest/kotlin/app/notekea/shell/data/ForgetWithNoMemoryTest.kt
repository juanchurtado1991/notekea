package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A line to forget is taken out of the memory note, never a reason to make one. */
class ForgetWithNoMemoryTest {
    private val fixture = ChatRunnerFixture()

    @Test
    fun `a line to forget with no memory note makes none`() = runTest {
        val done = fixture.run(emptyList(), ActionStep(ActionKind.FORGET, text = "Laura is Laura Castro"))

        assertEquals(
            true to emptySet<RelativePath>(),
            (done is Outcome.Success) to fixture.store.texts.keys
        )
    }
}
