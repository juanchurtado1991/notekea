package app.notekea.documents.presentation

import androidx.lifecycle.ViewModelStore
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FakeFileOpener
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.documents.domain.CountingPdfPages
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A PDF's tab: its pages are drawn as they come into view, those near the one read are kept, and the open PDF is let go
 * with the tab.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DocumentViewerViewModelTest : ViewModelTestBase() {
    private val pages = CountingPdfPages()

    private fun viewModel(reader: DocumentReader = TextReader()) = DocumentViewerViewModel(
        VAULT,
        GUIDE,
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

    private class TextReader : DocumentReader {
        override suspend fun read(
            vaultPath: String,
            path: RelativePath,
            format: DocumentFormat?
        ): Outcome<DocumentText, DocumentError> = Outcome.Success(DocumentText("## Page 1\n\nTrams.\n"))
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
    }
}
