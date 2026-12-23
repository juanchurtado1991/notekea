package app.notekea.documents.presentation

import androidx.lifecycle.ViewModelStore
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FakeFileOpener
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.documents.domain.CountingPdfPages
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * A PDF's tab: its pages are drawn as they come into view, those near the one read are kept, and the open PDF is let go
 * with the tab.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DocumentViewerViewModelTest : ViewModelTestBase() {
    private val pages = CountingPdfPages()

    private fun viewModel(
        reader: DocumentReader = TextReader(),
        document: RelativePath = GUIDE
    ) = DocumentViewerViewModel(
        VAULT,
        document,
        reader,
        pages,
        FakeFileOpener(),
        FakeAppDispatchers(testDispatcher)
    )

    // The code review of 2026-11-22: a page whose drawing threw was taken as still being drawn, for good.
    @Test
    fun `a page whose drawing broke is drawn the next time it comes into view`() = runTest(testDispatcher) {
        val viewModel = viewModel()

        pages.brokenRenders = 1
        advanceUntilIdle()
        viewModel.onIntent(DocumentViewerIntent.OnPageShown(0))
        advanceUntilIdle()
        val broken = viewModel.state.value.pages.keys
        viewModel.onIntent(DocumentViewerIntent.OnPageShown(0))
        advanceUntilIdle()

        assertEquals(
            listOf(emptySet<Int>(), setOf(0)),
            listOf(broken, viewModel.state.value.pages.keys)
        )
    }

    // The code review of 2026-11-22: a document whose reading threw left its tab on the spinner for good.
    @Test
    fun `a document whose reading breaks stops loading and says why`() = runTest(testDispatcher) {
        val viewModel = viewModel(BrokenReader())

        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(false, DocumentError.Unreadable(BROKEN)),
            listOf(viewModel.state.value.isLoading, viewModel.state.value.error)
        )
    }

    @Test
    fun `a page in view is drawn, and a tab that leaves the screen lets its PDF go and draws no more`() =
        runTest(testDispatcher) {
            val viewModel = viewModel()
            val store = ViewModelStore().apply { put("document", viewModel) }

            advanceUntilIdle()
            viewModel.onIntent(DocumentViewerIntent.OnPageShown(0))
            advanceUntilIdle()
            val gate = CompletableDeferred<Unit>()
            pages.renderGate = gate
            viewModel.onIntent(DocumentViewerIntent.OnPageShown(1))
            advanceUntilIdle()

            store.clear()
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(
                listOf<Any>(setOf(0), listOf(0), 1),
                listOf(viewModel.state.value.pages.keys, pages.rendered, pages.releases)
            )
        }

    // The pages kept were those near the last one drawn: a far page scrolled past, drawn late, dropped the one read.
    @Test
    fun `scrolling far and back keeps the page read, and draws none of those scrolled past`() =
        runTest(testDispatcher) {
            val viewModel = viewModel()

            advanceUntilIdle()
            viewModel.onIntent(DocumentViewerIntent.OnPageShown(1))
            advanceUntilIdle()
            val gate = CompletableDeferred<Unit>()
            pages.renderGate = gate

            listOf(30, 50, 1).forEach {
                viewModel.onIntent(DocumentViewerIntent.OnPageShown(it))
                advanceUntilIdle()
            }

            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(
                listOf<Any>(setOf(1), listOf(1, 1)),
                listOf(viewModel.state.value.pages.keys, pages.rendered)
            )
        }

    @Test
    fun `a document that changes on disk is read and drawn again where it was, and one that did not is not`() =
        runTest(testDispatcher) {
            val reader = TextReader()
            val viewModel = viewModel(reader)
            advanceUntilIdle()
            listOf(0, 1, 2).forEach { viewModel.onIntent(DocumentViewerIntent.OnPageShown(it)) }
            viewModel.onIntent(DocumentViewerIntent.OnReveal(0..5, 1))
            viewModel.onIntent(DocumentViewerIntent.OnFileSeen(NoteFile(GUIDE, 10, SAVED)))
            viewModel.onIntent(DocumentViewerIntent.OnFileSeen(NoteFile(GUIDE, 10, SAVED)))
            advanceUntilIdle()
            val before = pages.rendered.toList()

            reader.text = "Buses."
            pages.pageCount = 2
            pages.rendered.clear()
            val isLoading = mutableListOf<Boolean>()
            backgroundScope.launch { viewModel.state.collect { isLoading += it.isLoading } }
            viewModel.onIntent(DocumentViewerIntent.OnFileSeen(NoteFile(GUIDE, 12, SAVED + 1.minutes)))
            advanceUntilIdle()
            val state = viewModel.state.value

            assertEquals(
                listOf<Any?>(listOf(0, 1, 2), listOf(0, 1), setOf(0, 1), DocumentBlock.of("Buses."), 2, null, false),
                listOf(
                    before,
                    pages.rendered,
                    state.pages.keys,
                    state.blocks,
                    state.pageCount,
                    state.shown,
                    true in isLoading
                )
            )
        }

    @Test
    fun `a document shown stays while it cannot be read again, and a new reading takes its place`() =
        runTest(testDispatcher) {
            val states = listOf(GUIDE, NOTES).map { document ->
                val reader = TextReader()
                val viewModel = viewModel(reader, document)
                viewModel.onIntent(DocumentViewerIntent.OnFileSeen(NoteFile(document, 10, SAVED)))
                advanceUntilIdle()
                viewModel.onIntent(DocumentViewerIntent.OnPageShown(0))
                viewModel.onIntent(DocumentViewerIntent.OnReveal(0..5, 1))
                advanceUntilIdle()
                val before = viewModel.state.value

                reader.text = null
                pages.pageCount = 0
                viewModel.onIntent(DocumentViewerIntent.OnFileSeen(NoteFile(document, 11, SAVED)))
                advanceUntilIdle()
                val during = viewModel.state.value

                reader.text = "Buses."
                pages.pageCount = 2
                viewModel.onIntent(DocumentViewerIntent.OnFileSeen(NoteFile(document, 12, SAVED)))
                advanceUntilIdle()
                pages.pageCount = 3
                (before == during) to viewModel.state.value.blocks
            }

            assertEquals(List(2) { true to DocumentBlock.of("Buses.") }, states)
        }

    @Test
    fun `a document that could not be read shows once it is whole`() = runTest(testDispatcher) {
        val reader = TextReader().apply { text = null }
        val viewModel = viewModel(reader, NOTES)
        viewModel.onIntent(DocumentViewerIntent.OnFileSeen(NoteFile(NOTES, 10, SAVED)))
        advanceUntilIdle()
        val broken = viewModel.state.value.error

        reader.text = "Buses."
        viewModel.onIntent(DocumentViewerIntent.OnFileSeen(NoteFile(NOTES, 11, SAVED)))
        advanceUntilIdle()

        val state = viewModel.state.value

        assertEquals(
            listOf<Any?>(DocumentError.Unreadable(BROKEN), null, DocumentBlock.of("Buses.")),
            listOf(broken, state.error, state.blocks)
        )
    }

    /** A document holding [text], or one that cannot be read. */
    private class TextReader : DocumentReader {
        var text: String? = "## Page 1\n\nTrams.\n"

        override suspend fun read(
            vaultPath: String,
            path: RelativePath,
            format: DocumentFormat?
        ): Outcome<DocumentText, DocumentError> = text
            ?.let { Outcome.Success(DocumentText(it)) }
            ?: Outcome.Failure(DocumentError.Unreadable(BROKEN))
    }

    private class BrokenReader : DocumentReader {
        override suspend fun read(
            vaultPath: String,
            path: RelativePath,
            format: DocumentFormat?
        ): Outcome<DocumentText, DocumentError> = error(BROKEN)
    }

    private companion object {
        const val VAULT = "/home/ana/Notes"
        const val BROKEN = "The PDF broke"
        val GUIDE = RelativePath("Guide.pdf")
        val NOTES = RelativePath("Notes.docx")
        val SAVED = Instant.parse("2026-12-22T09:00:00Z")
    }
}
