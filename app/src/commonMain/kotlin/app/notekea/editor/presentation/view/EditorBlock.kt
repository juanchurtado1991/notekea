package app.notekea.editor.presentation.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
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
 * A block the cursor is not in, drawn as it reads with Find's [marks], [textStart] into the note. [onClick] (where,
 * drawn how tall, with Shift) puts the cursor in it; [onCellClick] in a table's cell.
 * A deck's ([isDeck]) study cards are cards. Its last blank lines keep their height; links take their clicks.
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
        MaterialTheme.typography.bodyLarge.lineHeight.toDp()
    }

    val blankHeight by rememberUpdatedState(newValue = lineHeight * blankLines)
    val currentOnClick by rememberUpdatedState(newValue = onClick)
    val currentOnCellClick by rememberUpdatedState(newValue = onCellClick)

    val card = remember(content, textStart, isDeck) {
        NoteCard.of(text = content, start = textStart, isDeck = isDeck)
    }

    val isTable = remember(content) {
        TableText.of(text = content) != null
    }

    val cells = remember {
        { row: Int, column: Int ->
            Modifier.cellPress(isMenuKept = false) { currentOnCellClick(row, column, it) }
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

    Column(modifier = modifier.fillMaxWidth().then(other = clicks)) {
        if (card != null) {
            EditorBlockCard(
                card = card,
                text = content,
                attachments = attachments,
                onIntent = onIntent,
                marks = marks
            )
        } else if (isTable) {
            EditorTable(
                text = content,
                textStart = textStart,
                attachments = attachments,
                onIntent = onIntent,
                cells = cells
            )
        } else {
            ReadingView(
                text = content,
                attachments = attachments,
                onIntent = onIntent,
                marks = marks,
                isSelectable = false,
                textStart = textStart
            )
        }

        Spacer(modifier = Modifier.height(height = blankHeight))
    }
}

@Preview
@Composable
private fun EditorBlockPreview() {
    NotekeaPreviewThemes {
        EditorBlock(
            text = PREVIEW_TEXT,
            textStart = 0,
            attachments = emptyList(),
            onIntent = {},
            onClick = { _, _, _ -> },
            onCellClick = { _, _, _ -> },
            isDeck = false,
            marks = null
        )
    }
}
