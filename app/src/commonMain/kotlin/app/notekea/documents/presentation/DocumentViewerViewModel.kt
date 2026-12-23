package app.notekea.documents.presentation

import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FileOpener
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.designsystem.images.decodedImage
import app.notekea.documents.domain.PdfPages
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import kotlinx.coroutines.Job

/**
 * A vault document in a read-only tab: a PDF as its real pages, drawn as they come into view, any other as its text; a
 * cited passage is scrolled to and marked. A document that changes on disk is read again where it was being read.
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
    private var file: NoteFile? = null
    private val drawing = mutableMapOf<Int, Job>()
    private var loading = launchGuarded(::showLoadFailure) { load() }

    override fun handleIntent(intent: DocumentViewerIntent) {
        when (intent) {
            is DocumentViewerIntent.OnReveal -> {
                launchLogged(
                    FAILED_MESSAGE,
                    Severity.Warn
                ) { reveal(intent.range, intent.count) }
            }

            is DocumentViewerIntent.OnPageShown -> {
                show(intent.page)
            }

            is DocumentViewerIntent.OnFileSeen -> {
                follow(intent.file)
            }

            DocumentViewerIntent.OnOpenInApp -> {
                launchLogged(
                    FAILED_MESSAGE,
                    Severity.Warn
                ) { fileOpener.open(vaultPath, path) }
            }
        }
    }

    private val isShown: Boolean
        get() = state.value.isPaged || text != null

    /** Reads the document again when [seen] is not as it was. */
    private fun follow(seen: NoteFile) {
        val before = file
        file = seen
        if (before == null || before == seen) return

        loading.cancel()
        loading = launchGuarded(::showLoadFailure) { load() }
    }

    // The older pages stay until the new ones are drawn over them.
    private fun redraw() {
        val current = state.value
        val kept = (current.pages.keys + drawing.keys).filter { it < current.pageCount }

        drawing.values.forEach { it.cancel() }
        drawing.clear()
        reduce { it.copy(pages = it.pages.filterKeys { page -> page in kept }) }
        kept.forEach { draw(it) }
    }

    private suspend fun load() {
        val wasShown = isShown
        val read = reader.read(vaultPath, path)

        val pageCount = if (state.value.format?.isPaged == true) {
            pdfPages.count(vaultPath, path).valueOrNull() ?: 0
        } else {
            0
        }

        // Another program may be half way through writing it: what is shown stays until it can be read again.
        val isUnreadable = if (state.value.isPaged) pageCount == 0 else read is Outcome.Failure
        if (wasShown && isUnreadable) return

        // The passage marked was the older text's.
        if (wasShown) reduce { it.copy(shown = null) }

        when (read) {
            is Outcome.Success -> {
                text = read.value

                reduce {
                    it.copy(
                        isLoading = false,
                        error = null,
                        blocks = DocumentBlock.of(read.value.text),
                        pageCount = pageCount
                    )
                }
            }

            // A scanned PDF has no text, yet its pages can still be looked at.
            is Outcome.Failure -> {
                text = null
                reduce { it.copy(isLoading = false, error = read.error, pageCount = pageCount) }
            }
        }

        redraw()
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

    /**
     * Draws [page], and keeps only the pages near it, drawn or being drawn: a long PDF does not fill the memory, and
     * the pages scrolled past do not keep the one read waiting.
     */
    private fun show(page: Int) {
        val near = page - KEPT_PAGES..page + KEPT_PAGES

        drawing.filterKeys { it !in near }.forEach { (far, job) ->
            job.cancel()
            drawing -= far
        }

        reduce { it.copy(pages = it.pages.filterKeys { drawn -> drawn in near }) }

        val isDrawn = page in state.value.pages || drawing[page]?.isActive == true
        if (!isDrawn) draw(page)
    }

    private fun draw(page: Int) {
        drawing[page] = launchLogged(FAILED_MESSAGE, Severity.Warn) { render(page) }
    }

    private suspend fun render(page: Int) {
        val png = pdfPages.render(
            vaultPath,
            path,
            page,
            PAGE_SCALE
        )

        val image = png.valueOrNull()?.let { decodedImage(it, dispatchers.io) } ?: return
        reduce { it.copy(pages = it.pages + (page to image)) }
    }

    // A document whose reading throws shows its error, not the spinner for good; one already shown stays.
    private fun showLoadFailure(throwable: Throwable) {
        logger.w(throwable) { FAILED_MESSAGE }
        if (isShown) return

        reduce {
            it.copy(
                isLoading = false,
                error = DocumentError.Unreadable(throwable.message.orEmpty())
            )
        }
    }

    override fun onCleared() {
        // A large PDF is not kept in memory once its tab leaves the screen.
        pdfPages.release(vaultPath, path)
        super.onCleared()
    }

    private companion object {
        const val FAILED_MESSAGE = "The document could not be shown"
        const val PAGE_SCALE = 1.5f
        const val KEPT_PAGES = 6
    }
}
