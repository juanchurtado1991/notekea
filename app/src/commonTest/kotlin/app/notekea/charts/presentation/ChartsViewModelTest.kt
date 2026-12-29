package app.notekea.charts.presentation

import app.notekea.charts.data.GhostChartCodec
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartShape
import app.notekea.charts.presentation.view.ChartSamples
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.KeepUnsavedTextUseCase
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.CompletableDeferred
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
            VAULT,
            store,
            files,
            KeepUnsavedTextUseCase(files, store),
            codec,
            ValidateFileNameUseCase(),
            FindLinkersUseCase(
                NoteTextCache(store),
                JetBrainsMarkdownLinkFinder(),
                FakeVaultSettingsReader()
            )
        )
    }

    @Test
    fun `new chart asks a name, refuses one taken or none, and opens the chart named, made in the charts folder`() =
        runTest(testDispatcher) {
            files.existing += RelativePath("charts/Chart.canvas")
            val effect = async { viewModel.effects.first() }
            viewModel.onIntent(ChartsIntent.OnCreate)
            val asked = viewModel.state.value.isNaming
            val taken = refusalOf("Chart")
            val none = refusalOf("  ")
            viewModel.onIntent(ChartsIntent.OnCreateNamed(" Orders "))
            advanceUntilIdle()
            val path = RelativePath("charts/Orders.canvas")

            val refusals = listOf(NotesError.NameTaken("Chart"), NotesError.InvalidName)

            assertEquals(
                listOf(true) + refusals,
                listOf(asked, taken, none)
            )

            val opened = ChartsEffect.OpenChart(path)
            val isNaming = viewModel.state.value.isNaming

            assertEquals(
                listOf(Chart.EMPTY, opened, false),
                listOf(chartIn(path), effect.await(), isNaming)
            )
        }

    @Test
    fun `a new chart opens by the path of the charts folder the vault has`() = runTest(testDispatcher) {
        files.existing += RelativePath("Charts")
        val effect = async { viewModel.effects.first() }

        viewModel.onIntent(ChartsIntent.OnCreate)
        viewModel.onIntent(ChartsIntent.OnCreateNamed("Orders"))
        advanceUntilIdle()

        assertEquals(ChartsEffect.OpenChart(RelativePath("Charts/Orders.canvas")), effect.await())
    }

    // The code review of 2026-12-20 (S6): the Charts tab refused only the same file in its folder, while a note's
    // More › Chart refused a chart of that name anywhere, in any case; an embed of either name would point at two.
    @Test
    fun `a new chart may not take the name of a chart in another folder, in any case`() = runTest(testDispatcher) {
        viewModel.onIntent(ChartsIntent.OnFilesChange(listOf(FLOW)))
        advanceUntilIdle()
        viewModel.onIntent(ChartsIntent.OnCreate)
        viewModel.onIntent(ChartsIntent.OnCreateNamed("orders"))
        advanceUntilIdle()

        assertEquals(
            NotesError.NameTaken("orders"),
            viewModel.state.value.nameError
        )
    }

    @Test
    fun `the list reads its charts only while it shows, and one that is no canvas has none`() =
        runTest(testDispatcher) {
            store.texts[FLOW] = codec.write(Chart.EMPTY)
            store.texts[BROKEN] = "not json"
            val files = ChartsIntent.OnFilesChange(listOf(FLOW, BROKEN))
            viewModel.onIntent(files)
            advanceUntilIdle()
            val before = viewModel.state.value.listed.keys
            show(emptySet())
            val state = viewModel.state.value
            val expected = listOf(emptySet(), setOf(FLOW), setOf(BROKEN))
            val actual = listOf(before, state.listed.keys, state.unreadable)
            assertEquals(expected, actual)
        }

    @Test
    fun `an edit is saved to the chart's file a moment after`() = runTest(testDispatcher) {
        onDisk(FLOW)
        val open = setOf(FLOW)
        show(open, false)
        val add = ChartEdit.Add(ChartShape.DIAMOND, 0, 0)
        viewModel.onIntent(ChartsIntent.OnEdit(FLOW, add))
        val before = chartIn(FLOW)?.nodes?.size
        advanceTimeBy(ChartsViewModel.SAVE_DELAY_MILLIS + 1)
        val after = chartIn(FLOW)?.nodes?.size
        val sizes = listOf(before, after)
        val expected = listOf(0, 1)
        assertEquals(expected, sizes)
    }

    // The charts review: a chart closed before its save waited lost the edit, and a deleted one came back.
    @Test
    fun `a chart closed is saved at once, and one whose file is gone is not written back`() = runTest(testDispatcher) {
        onDisk(FLOW)
        onDisk(GONE)

        show(
            setOf(FLOW, GONE),
            false
        )

        edited(FLOW)
        edited(GONE)
        files.existing -= GONE
        store.texts -= GONE
        show(emptySet(), false)
        val saved = listOf(chartIn(FLOW)?.nodes?.size, chartIn(GONE))

        assertEquals(
            listOf(1, null),
            saved
        )
    }

    @Test
    fun `a chart that moves away as it is saved is not made again in its old place`() = runTest(testDispatcher) {
        onDisk(FLOW)
        show(setOf(FLOW), false)
        edited(FLOW)
        // The files were asked before the move, the text after it.
        store.texts -= FLOW
        val isFlushed = flushed()

        assertEquals(
            listOf<Any?>(true, null, null),
            listOf(isFlushed, chartIn(FLOW), viewModel.state.value.saveError)
        )
    }

    // Told of no move, the charts saved to the old place: its file was gone, and the edit with it.
    @Test
    fun `an edit goes with its chart when its folder moves, before and after it is saved, and one arriving late`() =
        runTest(testDispatcher) {
            onDisk(FLOW)
            show(setOf(FLOW), false)
            edited(FLOW)
            moveOnDisk()
            advanceTimeBy(ChartsViewModel.SAVE_DELAY_MILLIS + 1)
            told(FLOW.folder, MOVED.folder)
            edited(FLOW)
            show(setOf(MOVED), false)
            edited(MOVED)
            val isFlushed = flushed()
            viewModel.onIntent(ChartsIntent.OnUndo(MOVED))

            assertEquals(
                listOf<Any?>(true, 3, null, 2),
                listOf(isFlushed, chartIn(MOVED)?.nodes?.size, chartIn(FLOW), drawnIn(MOVED))
            )
        }

    // The links of the vault are updated between the move and its notice, and the tree is read again meanwhile.
    @Test
    fun `an edit saved and its file read again between the move and its notice goes with the chart`() =
        runTest(testDispatcher) {
            onDisk(FLOW)
            show(setOf(FLOW), false)
            edited(FLOW)
            moveOnDisk()
            advanceTimeBy(ChartsViewModel.SAVE_DELAY_MILLIS + 1)
            viewModel.onIntent(ChartsIntent.OnFilesChange(listOf(MOVED)))
            advanceUntilIdle()
            told(FLOW, MOVED)
            val isFlushed = flushed()

            assertEquals(
                listOf<Any?>(true, 1, null, 1),
                listOf(isFlushed, chartIn(MOVED)?.nodes?.size, chartIn(FLOW), drawnIn(MOVED))
            )
        }

    @Test
    fun `a chart moved with nothing to save is let go with its tab, and followed back again`() =
        runTest(testDispatcher) {
            onDisk(FLOW)
            show(setOf(FLOW), false)
            moveOnDisk()
            told(FLOW, MOVED)
            moveOnDisk(MOVED, FLOW)
            told(MOVED, FLOW)
            edited(MOVED)
            val drawn = listOf(drawnIn(FLOW), drawnIn(MOVED))
            show(emptySet(), false)

            assertEquals(
                listOf(1, null, 1, emptySet<RelativePath>()),
                drawn + listOf(chartIn(FLOW)?.nodes?.size, viewModel.state.value.drawn.keys)
            )
        }

    @Test
    fun `the window closing waits for the edits not saved yet`() = runTest(testDispatcher) {
        store.suspendsLikeDisk = true
        onDisk(FLOW)
        show(setOf(FLOW), false)
        edited(FLOW)
        val saved = flushed()

        assertEquals(listOf<Any?>(true, 1), listOf(saved, chartIn(FLOW)?.nodes?.size))
    }

    // The save's failure went unread: the edit was taken for saved, and the next change in the vault put the old file
    // over it.
    @Test
    fun `an edit the disk refuses is said and kept, closed or not, until it can be written`() =
        runTest(testDispatcher) {
            onDisk(FLOW)
            show(setOf(FLOW), false)
            store.refused += FLOW
            edited(FLOW)
            advanceUntilIdle()
            val error = viewModel.state.value.saveError

            viewModel.onIntent(ChartsIntent.OnFilesChange(listOf(FLOW)))
            advanceUntilIdle()
            show(emptySet(), false)
            show(setOf(FLOW), false)
            val kept = drawnIn(FLOW)
            val isFlushed = flushed()

            store.refused -= FLOW
            show(emptySet(), false)

            assertEquals(
                listOf<Any?>(NotesError.OperationFailed(FLOW.value), 1, false, 1, null, null),
                listOf(
                    error,
                    kept,
                    isFlushed,
                    chartIn(FLOW)?.nodes?.size,
                    viewModel.state.value.saveError,
                    drawnIn(FLOW)
                )
            )
        }

    @Test
    fun `another chart saved leaves the notice of the one the disk refuses`() = runTest(testDispatcher) {
        onDisk(FLOW)
        onDisk(GONE)
        show(setOf(FLOW, GONE), false)
        store.refused += FLOW
        edited(FLOW)
        advanceUntilIdle()
        edited(GONE)
        advanceUntilIdle()

        assertEquals(
            NotesError.OperationFailed(FLOW.value) to 1,
            viewModel.state.value.saveError to chartIn(GONE)?.nodes?.size
        )
    }

    // The rename went on, and the edit was left waiting for a path the chart no longer had.
    @Test
    fun `a rename waits for the edit the disk refuses, and says so`() = runTest(testDispatcher) {
        onDisk(FLOW)
        show(setOf(FLOW), false)
        store.refused += FLOW
        edited(FLOW)
        viewModel.onIntent(ChartsIntent.OnRenameRequest(FLOW))
        viewModel.onIntent(ChartsIntent.OnRenameNamed("Sales"))
        advanceUntilIdle()
        val state = viewModel.state.value

        assertEquals(
            listOf<Any?>(FLOW, NotesError.OperationFailed(FLOW.value)),
            listOf(state.renaming, state.nameError)
        )
    }

    // Both wrote without reading the result: an empty chart file stayed, and nothing was said.
    @Test
    fun `a new chart and a copy the disk refuses are said, and leave no empty file`() = runTest(testDispatcher) {
        onDisk(FLOW)
        val created = RelativePath("charts/Sales.canvas")
        val copy = RelativePath("Flows/Orders copy.canvas")
        store.refused += listOf(created, copy)

        viewModel.onIntent(ChartsIntent.OnCreate)
        viewModel.onIntent(ChartsIntent.OnCreateNamed("Sales"))
        viewModel.onIntent(ChartsIntent.OnDuplicate(FLOW, "copy"))
        advanceUntilIdle()
        val state = viewModel.state.value

        assertEquals(
            listOf<Any?>(true, NotesError.OperationFailed(created.value), NotesError.OperationFailed(copy.value)),
            listOf(state.isNaming, state.nameError, state.saveError)
        )

        assertEquals(emptySet(), files.existing intersect setOf(created, copy))
    }

    // Every chart a note ever showed was kept and read again for as long as the vault was open.
    @Test
    fun `a chart is kept while a tab or a note shows it, and a deleted one is no longer drawn`() =
        runTest(testDispatcher) {
            onDisk(FLOW)
            show(setOf(FLOW), false)
            repeat(2) { embed(FLOW, true) }
            show(emptySet(), false)
            embed(FLOW, false)
            val byOneNote = drawnIn(FLOW)
            embed(FLOW, false)
            val byNone = drawnIn(FLOW)

            embed(FLOW, true)
            store.texts -= FLOW
            viewModel.onIntent(ChartsIntent.OnFilesChange(emptyList()))
            advanceUntilIdle()

            assertEquals(
                listOf(0, null, null),
                listOf(byOneNote, byNone, drawnIn(FLOW))
            )
        }

    // A chart the chat drew again while open was saved over at the next edit with the old drawing (review of
    // 2026-12-08): an open chart with nothing waiting to be saved shows its file again; one edited keeps its edit.
    @Test
    fun `a chart drawn again outside shows again when open, and one being edited keeps its edit`() =
        runTest(testDispatcher) {
            onDisk(FLOW)
            onDisk(GONE)

            show(
                setOf(FLOW, GONE),
                false
            )

            edited(GONE)

            val redrawn = Chart(
                ChartSamples.ORDERS.nodes.take(2),
                emptyList()
            )

            store.texts[FLOW] = codec.write(redrawn)
            store.texts[GONE] = codec.write(redrawn)
            val changed = ChartsIntent.OnFilesChange(listOf(FLOW, GONE))
            viewModel.onIntent(changed)
            advanceTimeBy(1)

            assertEquals(
                listOf(2, 1),
                listOf(drawnIn(FLOW), drawnIn(GONE))
            )
        }

    @Test
    fun `an edit over a chart drawn again outside goes to a copy beside it, and the chart shows as its file is`() =
        runTest(testDispatcher) {
            onDisk(FLOW)
            show(setOf(FLOW), false)
            edited(FLOW)
            val redrawn = codec.write(Chart(ChartSamples.ORDERS.nodes.take(2), emptyList()))
            store.texts[FLOW] = redrawn
            viewModel.onIntent(ChartsIntent.OnFilesChange(listOf(FLOW)))
            val effect = async { viewModel.effects.first() }
            val isFlushed = flushed()
            val copy = RelativePath("Flows/Orders (unsaved).canvas")

            assertEquals(
                listOf<Any?>(true, redrawn, 1, 2, ChartsEffect.UnsavedKept(FLOW, copy)),
                listOf(isFlushed, store.texts[FLOW], chartIn(copy)?.nodes?.size, drawnIn(FLOW), effect.await())
            )
        }

    @Test
    fun `an edit over a chart drawn again outside waits, and is said, while no copy can be made`() =
        runTest(testDispatcher) {
            onDisk(FLOW)
            show(setOf(FLOW), false)
            edited(FLOW)
            store.texts[FLOW] = codec.write(ChartSamples.ORDERS)
            files.failure = NotesError.OperationFailed(FLOW.value)
            val isFlushed = flushed()

            assertEquals(
                listOf<Any?>(false, 1, NotesError.OperationFailed(FLOW.value)),
                listOf(isFlushed, drawnIn(FLOW), viewModel.state.value.saveError)
            )
        }

    @Test
    fun `a file read as an edit of it is saved does not bring back the chart from before`() = runTest(testDispatcher) {
        onDisk(FLOW)
        show(setOf(FLOW), false)
        val disk = CompletableDeferred<Unit>()
        store.readGate = disk
        store.staleReads += codec.write(Chart.EMPTY)
        viewModel.onIntent(ChartsIntent.OnFilesChange(listOf(FLOW)))
        testDispatcher.scheduler.runCurrent()
        store.readGate = null
        edited(FLOW)
        val flushed = async { flushed() }
        testDispatcher.scheduler.runCurrent()
        disk.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(true, 1, 1),
            listOf(flushed.await(), drawnIn(FLOW), chartIn(FLOW)?.nodes?.size)
        )
    }

    private fun onDisk(path: RelativePath) {
        store.texts[path] = codec.write(Chart.EMPTY)
        files.existing += path
    }

    private fun moveOnDisk(from: RelativePath = FLOW, to: RelativePath = MOVED) {
        store.texts[to] = store.texts.remove(from).orEmpty()
        files.existing -= from
        files.existing += to
    }

    private fun told(from: RelativePath, to: RelativePath) {
        viewModel.onIntent(ChartsIntent.OnMoved(from, to))
        testDispatcher.scheduler.runCurrent()
    }

    private fun edited(path: RelativePath) {
        val add = ChartEdit.Add(ChartShape.DIAMOND, 0, 0)
        viewModel.onIntent(ChartsIntent.OnEdit(path, add))
    }

    @Test
    fun `delete says the notes that show the chart, and its yes sends it to the trash`() = runTest(testDispatcher) {
        store.texts[RelativePath("Shop.md")] = "![[Orders.canvas]]"
        store.texts[RelativePath("Other.md")] = "No chart."
        val orders = RelativePath("Orders.canvas")
        val notes = listOf(entry("Shop.md"), entry("Other.md"))
        viewModel.onIntent(ChartsIntent.OnNotesChange(notes))
        viewModel.onIntent(ChartsIntent.OnFilesChange(listOf(orders)))
        viewModel.onIntent(ChartsIntent.OnDeleteRequest(orders))
        advanceUntilIdle()
        val asked = viewModel.state.value.deleting
        val effect = async { viewModel.effects.first() }
        viewModel.onIntent(ChartsIntent.OnDeleteConfirm)
        advanceUntilIdle()
        val shop = listOf(RelativePath("Shop.md"))

        assertEquals(
            listOf(
                ChartDeletion(orders, shop),
                ChartsEffect.MoveToTrash(orders),
                null
            ),
            listOf(asked, effect.await(), viewModel.state.value.deleting)
        )
    }

    @Test
    fun `rename refuses a name another chart has, and has the tree rename it to a free one`() =
        runTest(testDispatcher) {
            val orders = RelativePath("Shop/Orders.canvas")
            files.existing += RelativePath("Shop/Stock.canvas")
            val effect = async { viewModel.effects.first() }
            viewModel.onIntent(ChartsIntent.OnRenameRequest(orders))
            viewModel.onIntent(ChartsIntent.OnRenameNamed("Stock"))
            advanceUntilIdle()
            val taken = viewModel.state.value.nameError
            viewModel.onIntent(ChartsIntent.OnRenameNamed(" Sales "))
            advanceUntilIdle()

            assertEquals(
                listOf(
                    NotesError.NameTaken("Stock"),
                    ChartsEffect.Rename(orders, "Sales.canvas"),
                    null
                ),
                listOf(taken, effect.await(), viewModel.state.value.renaming)
            )
        }

    @Test
    fun `a chart whose accents alone are joined is renamed, though the disk finds it under the name`() =
        runTest(testDispatcher) {
            val chart = RelativePath("Shop/Cafe\u0301.canvas")
            files.existing += listOf(chart, RelativePath("Shop/Caf\u00E9.canvas"))
            val effect = async { viewModel.effects.first() }
            viewModel.onIntent(ChartsIntent.OnRenameRequest(chart))
            viewModel.onIntent(ChartsIntent.OnRenameNamed("Caf\u00E9"))
            advanceUntilIdle()

            assertEquals(null, viewModel.state.value.nameError)
            assertEquals<Any>(ChartsEffect.Rename(chart, "Caf\u00E9.canvas"), effect.await())
        }

    @Test
    fun `duplicate writes the chart again beside it, named as a copy`() = runTest(testDispatcher) {
        val orders = RelativePath("Shop/Orders.canvas")
        val chart = Chart.EMPTY.copy(listOf(ChartSamples.ORDERS.nodes.first()))
        store.texts[orders] = codec.write(chart)
        viewModel.onIntent(ChartsIntent.OnDuplicate(orders, "copy"))
        advanceUntilIdle()
        val copy = RelativePath("Shop/Orders copy.canvas")
        assertEquals(chart, chartIn(copy))
    }

    // The code review of 2026-12-11: a change still waiting to be saved was lost by a rename, and missing in a copy.
    @Test
    fun `a rename saves the change waiting first, and a copy has it`() = runTest(testDispatcher) {
        onDisk(FLOW)
        show(setOf(FLOW), false)
        edited(FLOW)
        viewModel.onIntent(ChartsIntent.OnDuplicate(FLOW, "copy"))
        viewModel.onIntent(ChartsIntent.OnRenameRequest(FLOW))
        val effect = async { viewModel.effects.first() }
        viewModel.onIntent(ChartsIntent.OnRenameNamed("Sales"))
        testDispatcher.scheduler.runCurrent()
        val savedWhenRenamed = chartIn(FLOW)?.nodes?.size
        effect.await()
        val copy = RelativePath("Flows/Orders copy.canvas")

        assertEquals(
            listOf(1, 1),
            listOf(savedWhenRenamed, chartIn(copy)?.nodes?.size)
        )
    }

    private suspend fun flushed(): Boolean {
        val done = CompletableDeferred<Boolean>()
        viewModel.onIntent(ChartsIntent.OnFlushRequest(done))
        return done.await()
    }

    private fun drawnIn(path: RelativePath): Int? = viewModel.state.value.drawn[path]
        ?.nodes
        ?.size

    private fun TestScope.embed(path: RelativePath, isShown: Boolean) {
        viewModel.onIntent(ChartsIntent.OnEmbedShown(path, isShown))
        advanceUntilIdle()
    }

    private fun TestScope.refusalOf(name: String): NotesError? {
        viewModel.onIntent(ChartsIntent.OnCreateNamed(name))
        advanceUntilIdle()
        return viewModel.state.value.nameError
    }

    private fun chartIn(path: RelativePath): Chart? {
        val text = store.texts[path] ?: return null
        return codec.read(text)
    }

    private fun TestScope.show(open: Set<RelativePath>, isListShown: Boolean = true) {
        val shown = ChartsIntent.OnShownChange(isListShown, open)
        viewModel.onIntent(shown)
        advanceUntilIdle()
    }

    private companion object {
        val FLOW = RelativePath("Flows/Orders.canvas")
        val MOVED = RelativePath("Shop/Flows/Orders.canvas")
        val BROKEN = RelativePath("Broken.canvas")
        val GONE = RelativePath("Gone.canvas")
    }
}
