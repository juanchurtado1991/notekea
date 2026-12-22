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

    val tasks = remember(text) { taskFinder.tasks(text.source) }

    val background = MaterialTheme.colorScheme.surface

    tasks.forEach { task ->
        key(task.stateIndex) {
            TaskBoxOver(
                result,
                text.toShown(offset = windowStart + task.stateIndex) - 1,
                task.isDone,
                {
                    onIntent(EditorIntent.OnTaskToggle(windowStart + task.stateIndex))
                },
                background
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
        layout,
        page::editableLinkAt,
        { link ->
            page
                .shown
                .linkAt(link.first)
                ?.let { onIntent(EditorIntent.OnPieceEdit(it.start until it.end)) }
        },
        Modifier
            .fillMaxWidth()
            .padding(paddingValues = quoteMargins(page.shown.wholeQuote))
            .onPlaced { page.textPlace = it }
    ) {
        WithText {
            QuoteBackgrounds(layout, shown)
            CodeBlockBackgrounds(layout, shown)
        }

        innerTextField()

        WithText {
            TaskCheckboxes(layout, shown, onIntent)
            CalloutTitles(layout, shown)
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
            val start = text.toShown(text.window.min + it.first)
            start..text.toShown(text.window.min + it.last + 1)
        }
    }

    val color = MaterialTheme.colorScheme.surfaceVariant

    val padding = with(LocalDensity.current) { NotekeaDimensions.SpacingXs.toPx() }

    val radius = with(LocalDensity.current) { NotekeaDimensions.ControlRadius.toPx() }

    Canvas(Modifier.matchParentSize()) {
        blocks.forEach { block ->
            val top = result.getLineTop(result.getLineForOffset(block.first))

            val bottom = result.getLineBottom(
                result.getLineForOffset(block.last)
            )

            drawRoundRect(
                color,
                Offset(
                    -padding,
                    top
                ),
                Size(
                    size.width + 2 * padding,
                    bottom - top
                ),
                CornerRadius(radius, radius)
            )
        }
    }
}
