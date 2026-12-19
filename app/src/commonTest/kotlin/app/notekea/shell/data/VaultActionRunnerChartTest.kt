package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A chart the chat draws again under its name ("improve the chart" made "FODA 1", dogfood 2026-12-07): written over at
 * Do it, Undo's back, never over a change made since its card.
 */
class VaultActionRunnerChartTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store

    private fun redrawn(before: String) = ActionStep(
        kind = ActionKind.CREATE_CHART,
        title = "FODA",
        text = "## Fortalezas\nConstancia\n## Debilidades\nTiempo",
        notes = listOf(FODA),
        line = before,
        content = listOf(NoteDraft(path = FODA, text = AFTER))
    )

    // Followed, the chart drawn again opens as a chart made does.
    @Test
    fun `the chart is written over and opened, and Undo brings it back`() = runTest {
        store.texts[FODA] = BEFORE

        val done = fixture.run(emptyList(), redrawn(before = BEFORE))
        val after = store.texts[FODA]
        val opened = (done as Outcome.Success).value.opened
        fixture.undo(done = done)

        assertEquals(
            expected = listOf(AFTER, FODA, BEFORE),
            actual = listOf(after, opened, store.texts[FODA])
        )
    }

    @Test
    fun `a chart edited since its card is left as it is`() = runTest {
        val edited = "{\"nodes\":[{\"id\":\"moved\"}],\"edges\":[]}"
        store.texts[FODA] = edited

        val done = fixture.run(emptyList(), redrawn(before = BEFORE))

        assertEquals(
            expected = listOf<Any?>(Outcome.Failure(error = ActionProblem.NoteChanged(name = "FODA")), edited),
            actual = listOf(done, store.texts[FODA])
        )
    }

    private companion object {
        val FODA = RelativePath(value = "FODA.canvas")
        const val BEFORE = "{\"nodes\":[],\"edges\":[]}"
        const val AFTER = "{\"nodes\":[{\"id\":\"g1\"}],\"edges\":[]}"
    }
}
