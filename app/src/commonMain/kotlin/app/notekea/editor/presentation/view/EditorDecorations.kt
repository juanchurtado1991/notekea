package app.notekea.editor.presentation.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.core.presentation.designsystem.components.markdown.LinkEditArea
import app.notekea.core.presentation.designsystem.components.markdown.TaskBoxOver
import app.notekea.core.presentation.designsystem.components.markdown.WithText
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.editor.presentation.markdown.MarkdownHighlighter
import app.notekea.editor.presentation.markdown.ShownText
import app.notekea.editor.presentation.model.EditorIntent

/**
 * A clickable checkbox over the `[ ]` / `[x]` of every task of the text the field shows ([shown]), placed with that
 * text's [layout] and covering the brackets; a click toggles the character in the note and leaves the focus in the
 * text. It recomposes on every keystroke, which only moves these boxes.
 */
@Composable
private fun TaskCheckboxes(
    layout: () -> TextLayoutResult?,
    shown: () -> ShownText,
    onIntent: (EditorIntent) -> Unit
) {
    val taskFinder = remember { TaskFinder() }

    val result = layout() ?: return
    val text = shown()
    val windowStart = text.window.min

    val tasks = remember(text) { taskFinder.tasks(text = text.source) }

    val background = MaterialTheme.colorScheme.surface

    tasks.forEach { task ->
        key(task.stateIndex) {
            TaskBoxOver(
                layout = result,
                boxStart = text.toShown(offset = windowStart + task.stateIndex) - 1,
                isDone = task.isDone,
                onClick = {
                    onIntent(EditorIntent.OnTaskToggle(stateIndex = windowStart + task.stateIndex))
                },
                background = background
            )
        }
    }
}

/**
 * What is drawn with the text the [page]'s field shows: behind it, its code's and its quotes' backgrounds; over it, the
 * tasks' checkboxes and the callouts' icons. A text that is one quote keeps the margins it is drawn with.
 */
internal fun decoratorOf(
    page: EditorPageState,
    onIntent: (EditorIntent) -> Unit
): TextFieldDecorator = TextFieldDecorator { innerTextField ->
    val layout = page::currentLayout
    // Read here, so what is drawn with the text is composed again with each new one.
    val text = page.shown
    val shown = { text }

    LinkEditArea(
        layout = layout,
        linkAt = page::editableLinkAt,
        onEdit = { link ->
            page
                .shown
                .linkAt(index = link.first)
                ?.let { onIntent(EditorIntent.OnPieceEdit(range = it.start until it.end)) }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(paddingValues = quoteMargins(quote = page.shown.wholeQuote))
            .onPlaced { page.textPlace = it }
    ) {
        WithText {
            QuoteBackgrounds(layout = layout, shown = shown)
            CodeBlockBackgrounds(layout = layout, shown = shown)
        }

        innerTextField()

        WithText {
            TaskCheckboxes(layout = layout, shown = shown, onIntent = onIntent)
            CalloutTitles(layout = layout, shown = shown)
        }
    }
}

/**
 * The background of every fenced code block, behind its whole lines from one fence to the other and a little beyond
 * the text on each side, as a block: shading only the characters left a ragged edge and hid the spaces ending a line.
 */
@Composable
private fun BoxScope.CodeBlockBackgrounds(layout: () -> TextLayoutResult?, shown: () -> ShownText) {
    val highlighter = remember { MarkdownHighlighter() }

    val result = layout() ?: return
    val text = shown()

    val blocks = remember(text) {
        highlighter.codeBlocks(text = text.source).map {
            val start = text.toShown(offset = text.window.min + it.first)
            start..text.toShown(offset = text.window.min + it.last + 1)
        }
    }

    val color = MaterialTheme.colorScheme.surfaceVariant

    val padding = with(LocalDensity.current) { NotekeaDimensions.SpacingXs.toPx() }

    val radius = with(LocalDensity.current) { NotekeaDimensions.ControlRadius.toPx() }

    Canvas(modifier = Modifier.matchParentSize()) {
        blocks.forEach { block ->
            val top = result.getLineTop(lineIndex = result.getLineForOffset(offset = block.first))

            val bottom = result.getLineBottom(
                lineIndex = result.getLineForOffset(offset = block.last)
            )

            drawRoundRect(
                color = color,
                topLeft = Offset(
                    x = -padding,
                    y = top
                ),
                size = Size(
                    width = size.width + 2 * padding,
                    height = bottom - top
                ),
                cornerRadius = CornerRadius(x = radius, y = radius)
            )
        }
    }
}
