package app.notekea.shell.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ForgetWithNoMemoryTest {
    private val fixture = ChatRunnerFixture()

    @Test
    fun `a line to forget with no memory note makes none`() = runTest {
        val done = fixture.run(emptyList(), ActionStep(ActionKind.FORGET, text = "Laura is Laura Castro"))

        assertEquals(true to emptySet<RelativePath>(), (done is Outcome.Success) to fixture.store.texts.keys)
    }
}
