package app.notekea.shell.data.chat

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.writing.NoteDraft
import app.notekea.shell.data.ChatRunnerFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class VaultActionRunnerChartTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store

    private fun redrawn(before: String) = ActionStep(
        ActionKind.CREATE_CHART,
        title = "FODA",
        text = "## Fortalezas\nConstancia\n## Debilidades\nTiempo",
        notes = listOf(FODA),
        line = before,
        content = listOf(NoteDraft(FODA, AFTER))
    )

    @Test
    fun `the chart is written over and opened, and Undo brings it back`() = runTest {
        store.texts[FODA] = BEFORE

        val done = fixture.run(emptyList(), redrawn(BEFORE))
        val after = store.texts[FODA]
        val opened = (done as Outcome.Success).value.opened
        fixture.undo(done)

        assertEquals(listOf(AFTER, FODA, BEFORE), listOf(after, opened, store.texts[FODA]))
    }

    @Test
    fun `a chart edited since its card is left as it is`() = runTest {
        val edited = "{\"nodes\":[{\"id\":\"moved\"}],\"edges\":[]}"
        store.texts[FODA] = edited

        val done = fixture.run(emptyList(), redrawn(BEFORE))

        assertEquals(
            listOf<Any?>(Outcome.Failure(ActionProblem.NoteChanged("FODA")), edited),
            listOf(done, store.texts[FODA])
        )
    }

    private companion object {
        val FODA = RelativePath("FODA.canvas")
        const val BEFORE = "{\"nodes\":[],\"edges\":[]}"
        const val AFTER = "{\"nodes\":[{\"id\":\"g1\"}],\"edges\":[]}"
    }
}
