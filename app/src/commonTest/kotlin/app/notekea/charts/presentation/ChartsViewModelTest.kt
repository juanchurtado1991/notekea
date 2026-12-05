package app.notekea.charts.presentation

import app.notekea.charts.data.GhostChartCodec
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartShape
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The vault's charts: listed while the list shows, a new one under a free name, and an edit saved to its file. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChartsViewModelTest : ViewModelTestBase() {
    private val codec = GhostChartCodec()
    private val store = FakeNoteContentStore()
    private val files = FakeNoteFileOperations()

    private val viewModel by lazy {
        ChartsViewModel(vaultPath = VAULT, store = store, files = files, codec = codec)
    }

    @Test
    fun `a new chart takes the first free name, is written empty and opens`() =
        runTest(testDispatcher) {
            files.existing += RelativePath(value = "Chart.canvas")
            val effect = async { viewModel.effects.first() }
            viewModel.onIntent(intent = ChartsIntent.OnCreate)
            advanceUntilIdle()
            val path = RelativePath(value = "Chart 1.canvas")
            val opened = ChartsEffect.OpenChart(path = path)
            val expected = listOf(Chart.EMPTY, opened)
            val actual = listOf(chartIn(path = path), effect.await())
            assertEquals(expected = expected, actual = actual)
        }

    @Test
    fun `the list reads its charts only while it shows, and one that is no canvas has none`() =
        runTest(testDispatcher) {
            store.texts[FLOW] = codec.write(chart = Chart.EMPTY)
            store.texts[BROKEN] = "not json"
            viewModel.onIntent(intent = ChartsIntent.OnFilesChange(paths = listOf(FLOW, BROKEN)))
            advanceUntilIdle()
            val before = viewModel.state.value.listed.keys
            show(open = emptySet())
            val state = viewModel.state.value
            val expected = listOf(emptySet(), setOf(FLOW), setOf(BROKEN))
            val actual = listOf(before, state.listed.keys, state.unreadable)
            assertEquals(expected = expected, actual = actual)
        }

    @Test
    fun `an edit is saved to the chart's file a moment after`() = runTest(testDispatcher) {
        store.texts[FLOW] = codec.write(chart = Chart.EMPTY)
        val open = setOf(FLOW)
        show(open = open, isListShown = false)
        val add = ChartEdit.Add(shape = ChartShape.DIAMOND, x = 0, y = 0)
        viewModel.onIntent(intent = ChartsIntent.OnEdit(path = FLOW, edit = add))
        val before = chartIn(path = FLOW)?.nodes?.size
        advanceTimeBy(delayTimeMillis = ChartsViewModel.SAVE_DELAY_MILLIS + 1)
        val after = chartIn(path = FLOW)?.nodes?.size
        val sizes = listOf(before, after)
        val expected = listOf(0, 1)
        assertEquals(expected = expected, actual = sizes)
    }

    private fun chartIn(path: RelativePath): Chart? {
        val text = store.texts[path] ?: return null
        return codec.read(json = text)
    }

    private fun TestScope.show(open: Set<RelativePath>, isListShown: Boolean = true) {
        val shown = ChartsIntent.OnShownChange(isListShown = isListShown, open = open)
        viewModel.onIntent(intent = shown)
        advanceUntilIdle()
    }

    private companion object {
        val FLOW = RelativePath(value = "Flows/Orders.canvas")
        val BROKEN = RelativePath(value = "Broken.canvas")
    }
}
