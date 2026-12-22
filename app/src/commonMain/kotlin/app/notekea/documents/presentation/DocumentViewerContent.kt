package app.notekea.documents.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.documents.domain.PageMark
import app.notekea.resources.Res
import app.notekea.resources.document_loading
import app.notekea.resources.document_missing
import app.notekea.resources.document_no_text
import app.notekea.resources.document_open_in_app
import app.notekea.resources.document_unreadable
import org.jetbrains.compose.resources.stringResource

private const val PAGE_RATIO = 0.707f
private const val MARK_ALPHA = 0.35f
private const val TEXT_MAX_WIDTH_DP = 760
private const val PAGE_MAX_WIDTH_DP = 900

/**
 * A document's read-only tab: its name and "Open in the system's app" above, then a PDF's real pages (drawn as they
 * come into view) or the document's text; the passage asked for is scrolled to and marked.
 */
@Composable
fun DocumentViewerContent(
    state: DocumentViewerState,
    onIntent: (DocumentViewerIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize()) {
        Header(
            state.name,
            { onIntent(DocumentViewerIntent.OnOpenInApp) }
        )

        Box(
            Modifier.weight(1f).fillMaxWidth(),
            Alignment.TopCenter
        ) {
            when {
                state.isLoading -> {
                    NotekeaProgressIndicator(
                        stringResource(Res.string.document_loading),
                        Modifier.padding(NotekeaDimensions.SpacingXl)
                    )
                }

                state.isPaged -> {
                    Pages(
                        state,
                        { onIntent(DocumentViewerIntent.OnPageShown(it)) }
                    )
                }

                state.error != null -> {
                    Problem(state.error)
                }

                else -> {
                    Blocks(state)
                }
            }
        }
    }
}

@Composable
private fun Header(name: String, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(
            NotekeaDimensions.SpacingL,
            NotekeaDimensions.SpacingS
        ),
        Arrangement.spacedBy(NotekeaDimensions.SpacingM),
        Alignment.CenterVertically
    ) {
        Text(
            name,
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1
        )

        NotekeaButton(
            stringResource(Res.string.document_open_in_app),
            onOpen,
            style = NotekeaButtonStyle.SECONDARY
        )
    }
}

@Composable
private fun Pages(state: DocumentViewerState, onPageShown: (Int) -> Unit) {
    val list = rememberLazyListState()
    val shown = state.shown

    LaunchedEffect(shown?.count, shown?.page) {
        shown?.page?.let { list.animateScrollToItem(it) }
    }

    LazyColumn(
        state = list,
        modifier = Modifier.fillMaxSize().widthIn(max = PAGE_MAX_WIDTH_DP.dp),
        contentPadding = PaddingValues(NotekeaDimensions.SpacingL),
        verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingL)
    ) {
        items(
            state.pageCount,
            { it },
            { PAGE }
        ) { page ->
            LaunchedEffect(page) { onPageShown(page) }

            val marks = if (shown?.page == page) shown.marks else emptyList()

            Page(
                marks,
                state.pages[page]
            )
        }
    }
}

@Composable
private fun Page(marks: List<PageMark>, image: androidx.compose.ui.graphics.ImageBitmap?) {
    val ratio = image?.let {
        it.width.toFloat() / it.height
    } ?: PAGE_RATIO

    val markColor = MaterialTheme.colorScheme.tertiary.copy(MARK_ALPHA)

    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(ratio = ratio)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        image?.let {
            Image(
                it,
                null,
                Modifier.fillMaxSize()
            )
        }

        Canvas(Modifier.fillMaxSize()) {
            marks.forEach { mark ->
                drawRect(
                    markColor,
                    Offset(
                        mark.left * size.width,
                        mark.top * size.height
                    ),
                    Size(
                        mark.width * size.width,
                        mark.height * size.height
                    )
                )
            }
        }
    }
}

@Composable
private fun Blocks(state: DocumentViewerState) {
    val list = rememberLazyListState()
    val shown = state.shown

    val markColor = MaterialTheme.colorScheme.tertiary.copy(MARK_ALPHA)

    ScrollToPassage(list, state)

    LazyColumn(
        state = list,
        modifier = Modifier.fillMaxSize().widthIn(max = TEXT_MAX_WIDTH_DP.dp),
        contentPadding = PaddingValues(NotekeaDimensions.SpacingXl),
        verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        itemsIndexed(
            state.blocks,
            { _, block -> block.range.first },
            { _, block -> block.level }
        ) { _, block ->
            val isMarked =
                shown != null &&
                    block.range.first <= shown.range.last &&
                    block.range.last >= shown.range.first

            val marking = if (isMarked) Modifier.background(markColor) else Modifier

            Text(block.text, marking, style = styleOf(block))
        }
    }
}

@Composable
private fun ScrollToPassage(list: LazyListState, state: DocumentViewerState) {
    val shown = state.shown

    LaunchedEffect(shown?.count, state.blocks.size) {
        shown ?: return@LaunchedEffect
        val index = state.blocks.indexOfFirst { it.range.last >= shown.range.first }
        if (index >= 0) list.animateScrollToItem(index)
    }
}

@Composable
private fun styleOf(block: DocumentBlock) = when {
    // A document reads on the note's scale (NotekeaTypography), as its text does.
    block.level in 1..2 -> {
        MaterialTheme.typography.displaySmall
    }

    block.level >= 3 -> {
        MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
    }

    block.isTableRow -> {
        MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
    }

    else -> {
        MaterialTheme.typography.bodyLarge
    }
}

@Composable
private fun Problem(error: DocumentError) {
    val message = when (error) {
        DocumentError.Missing -> {
            stringResource(Res.string.document_missing)
        }

        DocumentError.NoText -> {
            stringResource(Res.string.document_no_text)
        }

        is DocumentError.Unreadable -> {
            stringResource(resource = Res.string.document_unreadable, error.message)
        }
    }

    Text(
        message,
        Modifier.padding(NotekeaDimensions.SpacingXl),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private const val PAGE = "page"

@Preview
@Composable
private fun DocumentViewerContentPreview() {
    NotekeaPreviewThemes {
        DocumentViewerContent(
            DocumentViewerState(
                "Lisbon guide.docx",
                DocumentFormat.WORD,
                false,
                blocks = DocumentBlock.of(
                    "# Lisbon\n\nTrams climb the hills of Alfama.\n\n## Food\n\nTry the pastéis de nata.\n"
                ),
                shown = ShownPassage(
                    10..40,
                    page = null,
                    marks = emptyList(),
                    count = 1
                )
            ),
            {}
        )
    }
}
