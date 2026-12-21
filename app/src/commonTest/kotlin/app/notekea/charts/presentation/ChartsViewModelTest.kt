package app.notekea.charts.presentation

import androidx.lifecycle.ViewModelStore
import app.notekea.charts.data.GhostChartCodec
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartShape
import app.notekea.charts.presentation.view.ChartSamples
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The vault's charts: listed while the list shows, a new one named, a delete asked, and an edit saved. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChartsViewModelTest : ViewModelTestBase() {
    private val codec = GhostChartCodec()
    private val store = FakeNoteContentStore()
    private val files = FakeNoteFileOperations()

    private val viewModel by lazy {
        ChartsViewModel(
            vaultPath = VAULT,
            store = store,
            files = files,
            codec = codec,
            validateFileName = ValidateFileNameUseCase(),
            findLinkers = FindLinkersUseCase(
                noteTextCache = NoteTextCache(contentStore = store),
                linkFinder = JetBrainsMarkdownLinkFinder()
            ),
            closing = closing
        )
    }

    private var closing: CoroutineScope = CoroutineScope(context = Dispatchers.Unconfined)

    @Test
    fun `new chart asks a name, refuses one taken or none, and opens the chart named, made in the charts folder`() =
        runTest(testDispatcher) {
            files.existing += RelativePath(value = "charts/Chart.canvas")
            val effect = async { viewModel.effects.first() }
            viewModel.onIntent(intent = ChartsIntent.OnCreate)
            val asked = viewModel.state.value.isNaming
            val taken = refusalOf(name = "Chart")
            val none = refusalOf(name = "  ")
            viewModel.onIntent(intent = ChartsIntent.OnCreateNamed(name = " Orders "))
            advanceUntilIdle()
            val path = RelativePath(value = "charts/Orders.canvas")

            val refusals = listOf(NotesError.NameTaken(name = "Chart"), NotesError.InvalidName)

            assertEquals(
                expected = listOf(true) + refusals,
                actual = listOf(asked, taken, none)
            )

            val opened = ChartsEffect.OpenChart(path = path)
            val isNaming = viewModel.state.value.isNaming

            assertEquals(
                expected = listOf(Chart.EMPTY, opened, false),
                actual = listOf(chartIn(path = path), effect.await(), isNaming)
            )
        }

    // The code review of 2026-12-20 (S6): the Charts tab refused only the same file in its folder, while a note's
    // More › Chart refused a chart of that name anywhere, in any case; an embed of either name would point at two.
    @Test
    fun `a new chart may not take the name of a chart in another folder, in any case`() =
        runTest(testDispatcher) {
            viewModel.onIntent(intent = ChartsIntent.OnFilesChange(attachments = listOf(FLOW)))
            advanceUntilIdle()
            viewModel.onIntent(intent = ChartsIntent.OnCreate)
            viewModel.onIntent(intent = ChartsIntent.OnCreateNamed(name = "orders"))
            advanceUntilIdle()

            assertEquals(
                expected = NotesError.NameTaken(name = "orders"),
                actual = viewModel.state.value.nameError
            )
        }

    @Test
    fun `the list reads its charts only while it shows, and one that is no canvas has none`() =
        runTest(testDispatcher) {
            store.texts[FLOW] = codec.write(chart = Chart.EMPTY)
            store.texts[BROKEN] = "not json"
            val files = ChartsIntent.OnFilesChange(attachments = listOf(FLOW, BROKEN))
            viewModel.onIntent(intent = files)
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
        onDisk(path = FLOW)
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

    // The charts review: a chart closed before its save waited lost the edit, and a deleted one came back.
    @Test
    fun `a chart closed is saved at once, and one whose file is gone is not written back`() =
        runTest(testDispatcher) {
            onDisk(path = FLOW)
            onDisk(path = GONE)

            show(
                open = setOf(FLOW, GONE),
                isListShown = false
            )

            edited(path = FLOW)
            edited(path = GONE)
            files.existing -= GONE
            store.texts -= GONE
            show(open = emptySet(), isListShown = false)
            val saved = listOf(chartIn(path = FLOW)?.nodes?.size, chartIn(path = GONE))

            assertEquals(
                expected = listOf(1, null),
                actual = saved
            )
        }

    @Test
    fun `the edits not saved yet are saved when the window closes`() = runTest(testDispatcher) {
        closing = this
        onDisk(path = FLOW)
        show(open = setOf(FLOW), isListShown = false)
        edited(path = FLOW)
        ViewModelStore().apply { put(key = "charts", viewModel = viewModel) }.clear()
        advanceUntilIdle()

        assertEquals(
            expected = 1,
            actual = chartIn(path = FLOW)?.nodes?.size
        )
    }

    // A chart the chat drew again while open was saved over at the next edit with the old drawing (review of
    // 2026-12-08): an open chart with nothing waiting to be saved shows its file again; one edited keeps its edit.
    @Test
    fun `a chart drawn again outside shows again when open, and one being edited keeps its edit`() =
        runTest(testDispatcher) {
            onDisk(path = FLOW)
            onDisk(path = GONE)

            show(
                open = setOf(FLOW, GONE),
                isListShown = false
            )

            edited(path = GONE)

            val redrawn = Chart(
                nodes = ChartSamples.ORDERS.nodes.take(n = 2),
                edges = emptyList()
            )

            store.texts[FLOW] = codec.write(chart = redrawn)
            store.texts[GONE] = codec.write(chart = redrawn)
            val changed = ChartsIntent.OnFilesChange(attachments = listOf(FLOW, GONE))
            viewModel.onIntent(intent = changed)
            advanceTimeBy(delayTimeMillis = 1)

            val open = viewModel.state.value.open

            assertEquals(
                expected = listOf(2, 1),
                actual = listOf(open[FLOW]?.nodes?.size, open[GONE]?.nodes?.size)
            )
        }

    private fun onDisk(path: RelativePath) {
        store.texts[path] = codec.write(chart = Chart.EMPTY)
        files.existing += path
    }

    private fun edited(path: RelativePath) {
        val add = ChartEdit.Add(shape = ChartShape.DIAMOND, x = 0, y = 0)
        viewModel.onIntent(intent = ChartsIntent.OnEdit(path = path, edit = add))
    }

    @Test
    fun `delete says the notes that show the chart, and its yes sends it to the trash`() =
        runTest(testDispatcher) {
            store.texts[RelativePath(value = "Shop.md")] = "![[Orders.canvas]]"
            store.texts[RelativePath(value = "Other.md")] = "No chart."
            val orders = RelativePath(value = "Orders.canvas")
            val notes = listOf(entry(path = "Shop.md"), entry(path = "Other.md"))
            viewModel.onIntent(intent = ChartsIntent.OnNotesChange(notes = notes))
            viewModel.onIntent(intent = ChartsIntent.OnFilesChange(attachments = listOf(orders)))
            viewModel.onIntent(intent = ChartsIntent.OnDeleteRequest(path = orders))
            advanceUntilIdle()
            val asked = viewModel.state.value.deleting
            val effect = async { viewModel.effects.first() }
            viewModel.onIntent(intent = ChartsIntent.OnDeleteConfirm)
            advanceUntilIdle()
            val shop = listOf(RelativePath(value = "Shop.md"))

            assertEquals(
                expected = listOf(
                    ChartDeletion(path = orders, usedBy = shop),
                    ChartsEffect.MoveToTrash(path = orders),
                    null
                ),
                actual = listOf(asked, effect.await(), viewModel.state.value.deleting)
            )
        }

    @Test
    fun `rename refuses a name another chart has, and has the tree rename it to a free one`() =
        runTest(testDispatcher) {
            val orders = RelativePath(value = "Shop/Orders.canvas")
            files.existing += RelativePath(value = "Shop/Stock.canvas")
            val effect = async { viewModel.effects.first() }
            viewModel.onIntent(intent = ChartsIntent.OnRenameRequest(path = orders))
            viewModel.onIntent(intent = ChartsIntent.OnRenameNamed(name = "Stock"))
            advanceUntilIdle()
            val taken = viewModel.state.value.nameError
            viewModel.onIntent(intent = ChartsIntent.OnRenameNamed(name = " Sales "))
            advanceUntilIdle()

            assertEquals(
                expected = listOf(
                    NotesError.NameTaken(name = "Stock"),
                    ChartsEffect.Rename(path = orders, name = "Sales.canvas"),
                    null
                ),
                actual = listOf(taken, effect.await(), viewModel.state.value.renaming)
            )
        }

    @Test
    fun `duplicate writes the chart again beside it, named as a copy`() = runTest(testDispatcher) {
        val orders = RelativePath(value = "Shop/Orders.canvas")
        val chart = Chart.EMPTY.copy(nodes = listOf(ChartSamples.ORDERS.nodes.first()))
        store.texts[orders] = codec.write(chart = chart)
        viewModel.onIntent(intent = ChartsIntent.OnDuplicate(path = orders, suffix = "copy"))
        advanceUntilIdle()
        val copy = RelativePath(value = "Shop/Orders copy.canvas")
        assertEquals(expected = chart, actual = chartIn(path = copy))
    }

    // The code review of 2026-12-11: a change still waiting to be saved was lost by a rename, and missing in a copy.
    @Test
    fun `a rename saves the change waiting first, and a copy has it`() = runTest(testDispatcher) {
        onDisk(path = FLOW)
        show(open = setOf(FLOW), isListShown = false)
        edited(path = FLOW)
        viewModel.onIntent(intent = ChartsIntent.OnDuplicate(path = FLOW, suffix = "copy"))
        viewModel.onIntent(intent = ChartsIntent.OnRenameRequest(path = FLOW))
        val effect = async { viewModel.effects.first() }
        viewModel.onIntent(intent = ChartsIntent.OnRenameNamed(name = "Sales"))
        testDispatcher.scheduler.runCurrent()
        val savedWhenRenamed = chartIn(path = FLOW)?.nodes?.size
        effect.await()
        val copy = RelativePath(value = "Flows/Orders copy.canvas")

        assertEquals(
            expected = listOf(1, 1),
            actual = listOf(savedWhenRenamed, chartIn(path = copy)?.nodes?.size)
        )
    }

    private fun TestScope.refusalOf(name: String): NotesError? {
        viewModel.onIntent(intent = ChartsIntent.OnCreateNamed(name = name))
        advanceUntilIdle()
        return viewModel.state.value.nameError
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
        val GONE = RelativePath(value = "Gone.canvas")
    }
}
