package app.notekea.editor.presentation.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.presentation.designsystem.components.markdown.TextMarks
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.editor.domain.NoteCard
import app.notekea.editor.domain.TableText
import app.notekea.editor.presentation.attachments.AttachmentView
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.reading.ReadingView

private const val PREVIEW_TEXT = "Mix the **corn flour** with warm water.\n"

/**
 * A block the cursor is not in, drawn as it reads with Find's [marks]; [textStart] is its offset in the note. A deck's
 * ([isDeck]) study cards are cards.
 */
@Composable
internal fun EditorBlock(
    text: String,
    textStart: Int,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit,
    onClick: (position: Offset, drawnHeight: Float, isExtending: Boolean) -> Unit,
    onCellClick: (row: Int, column: Int, x: Float) -> Unit,
    isDeck: Boolean,
    marks: TextMarks?,
    modifier: Modifier = Modifier
) {
    val content = text.trimEnd()

    val blankLines = text.count { it == NEW_LINE_CHAR } - content.count { it == NEW_LINE_CHAR }

    val lineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.bodyLarge.lineHeight
            .toDp()
    }

    val blankHeight by rememberUpdatedState(lineHeight * blankLines)
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnCellClick by rememberUpdatedState(onCellClick)

    val card = remember(content, textStart, isDeck) {
        NoteCard.of(content, textStart, isDeck)
    }

    val isTable = remember(content) {
        TableText.of(text = content) != null
    }

    val cells = remember {
        { row: Int, column: Int ->
            Modifier.cellPress(false) { currentOnCellClick(row, column, it) }
        }
    }

    val clicks = Modifier
        .pointerHoverIcon(icon = PointerIcon.Text)
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown()

                waitForUpOrCancellation()?.let {
                    currentOnClick(
                        it.position,
                        size.height - blankHeight.toPx(),
                        currentEvent.keyboardModifiers.isShiftPressed
                    )
                }
            }
        }

    Column(modifier.fillMaxWidth().then(clicks)) {
        if (card != null) {
            EditorBlockCard(
                card,
                content,
                attachments,
                onIntent,
                marks
            )
        } else if (isTable) {
            EditorTable(
                content,
                textStart,
                attachments,
                onIntent,
                cells
            )
        } else {
            ReadingView(
                content,
                attachments,
                onIntent,
                marks = marks,
                isSelectable = false,
                textStart = textStart
            )
        }

        Spacer(Modifier.height(blankHeight))
    }
}

/** The page's [block] as an [EditorBlock], [text] being how much of it is drawn; clicks go to [page]. */
@Composable
internal fun PageBlock(
    page: EditorPageState,
    block: Int,
    text: String,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit,
    isDeck: Boolean,
    marks: TextMarks?
) {
    EditorBlock(
        text,
        page.items.blocks.start(block),
        attachments,
        onIntent,
        { position, drawnHeight, isExtending ->
            page.click(
                block,
                position,
                drawnHeight,
                isExtending
            )
        },
        { row, column, x ->
            page.clickCell(block, row, column, x)
        },
        isDeck,
        marks
    )
}

@Preview
@Composable
private fun EditorBlockPreview() {
    NotekeaPreviewThemes {
        EditorBlock(
            PREVIEW_TEXT,
            0,
            emptyList(),
            {},
            { _, _, _ -> },
            { _, _, _ -> },
            false,
            null
        )
    }
}

@Preview
@Composable
private fun PageBlockPreview() {
    val listState = rememberLazyListState()

    val page = remember(listState) {
        EditorPageState(
            TextFieldState(PREVIEW_TEXT),
            listState,
            FocusRequester(),
            { false }
        )
    }

    NotekeaPreviewThemes {
        PageBlock(
            page,
            0,
            PREVIEW_TEXT,
            emptyList(),
            {},
            false,
            null
        )
    }
}
