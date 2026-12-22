package app.notekea.documents.presentation

import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FileOpener
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.designsystem.images.decodedImage
import app.notekea.documents.domain.PdfPages
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity

/**
 * A document of the vault at [vaultPath] in a read-only tab (4.5): a PDF as its real pages, drawn as they come into
 * view, any other document as its text; a cited passage is scrolled to and marked, on its page for a PDF. "Open in the
 * system's app" opens it with [fileOpener].
 */
class DocumentViewerViewModel(
    private val vaultPath: String,
    private val path: RelativePath,
    private val reader: DocumentReader,
    private val pdfPages: PdfPages,
    private val fileOpener: FileOpener,
    private val dispatchers: AppDispatchers
) : BaseViewModel<DocumentViewerState, DocumentViewerIntent, Nothing>(
        DocumentViewerState(
            path.name,
            DocumentFormat.of(path)
        )
    ) {
    private var text: DocumentText? = null
    private val drawing = mutableSetOf<Int>()

    init {
        launchGuarded(::showLoadFailure) { load() }
    }

    override fun handleIntent(intent: DocumentViewerIntent) {
        when (intent) {
            is DocumentViewerIntent.OnReveal -> {
                launchLogged(
                    FAILED_MESSAGE,
                    Severity.Warn
                ) { reveal(intent.range, intent.count) }
            }

            is DocumentViewerIntent.OnPageShown -> {
                draw(intent.page)
            }

            DocumentViewerIntent.OnHidden -> {
                reduce { it.copy(pages = emptyMap()) }
                pdfPages.release(vaultPath, path)
            }

            DocumentViewerIntent.OnOpenInApp -> {
                launchLogged(
                    FAILED_MESSAGE,
                    Severity.Warn
                ) { fileOpener.open(vaultPath, path) }
            }
        }
    }

    private suspend fun load() {
        val read = reader.read(vaultPath, path)

        val pageCount = if (state.value.format?.isPaged == true) {
            pdfPages.count(vaultPath, path).valueOrNull() ?: 0
        } else {
            0
        }

        when (read) {
            is Outcome.Success -> {
                text = read.value

                reduce {
                    it.copy(
                        isLoading = false,
                        blocks = DocumentBlock.of(read.value.text),
                        pageCount = pageCount
                    )
                }
            }

            // A scanned PDF has no text, yet its pages can still be looked at.
            is Outcome.Failure -> {
                reduce { it.copy(isLoading = false, error = read.error, pageCount = pageCount) }
            }
        }

        state.value.shown?.let { reveal(it.range, it.count) }
    }

    private suspend fun reveal(range: IntRange, count: Int) {
        val read = text

        if (read == null || !state.value.isPaged) {
            return reduce {
                it.copy(
                    shown = ShownPassage(
                        range,
                        page = null,
                        marks = emptyList(),
                        count = count
                    )
                )
            }
        }

        val page = read
            .partAt(range.first)
            ?.number
            ?.minus(1)

        val passage = read.text.substring(
            range.first.coerceAtLeast(0),
            (range.last + 1).coerceAtMost(read.text.length)
        )

        val marks = page
            ?.let {
                pdfPages.marks(vaultPath, path, it, passage)
            }.orEmpty()

        reduce {
            it.copy(
                shown = ShownPassage(range, page = page, marks = marks, count = count)
            )
        }
    }

    private fun draw(page: Int) {
        val isDrawn = page in state.value.pages || !drawing.add(page)
        if (isDrawn) return

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            // A page whose drawing throws leaves [drawing], so it is drawn again when asked.
            try {
                render(page)
            } finally {
                drawing -= page
            }
        }
    }

    private suspend fun render(page: Int) {
        val png = pdfPages.render(
            vaultPath,
            path,
            page,
            PAGE_SCALE
        )

        val image = png.valueOrNull()?.let { decodedImage(it, dispatchers.io) }

        reduce { current ->
            // Only the pages near the one read stay drawn, so a long PDF does not fill the memory.
            val kept = current.pages.filterKeys {
                kotlin.math.abs(it - page) <= KEPT_PAGES
            }

            current.copy(
                pages = image?.let {
                    kept + (page to it)
                } ?: kept
            )
        }
    }

    // A document whose reading throws shows its error, not the spinner for good.
    private fun showLoadFailure(throwable: Throwable) {
        logger.w(throwable) { FAILED_MESSAGE }

        reduce {
            it.copy(
                isLoading = false,
                error = DocumentError.Unreadable(throwable.message.orEmpty())
            )
        }
    }

    override fun onCleared() {
        // A large PDF is not kept in memory once its tab is closed.
        pdfPages.release(vaultPath, path)
        super.onCleared()
    }

    private companion object {
        const val FAILED_MESSAGE = "The document could not be shown"
        const val PAGE_SCALE = 1.5f
        const val KEPT_PAGES = 6
    }
}
