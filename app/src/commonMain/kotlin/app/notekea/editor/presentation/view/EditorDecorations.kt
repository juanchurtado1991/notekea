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
 * A checkbox over the brackets of every task in [shown], placed with [layout]; a click toggles the character in the
 * note and keeps the focus in the text.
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
 * What is drawn with the [page]'s field text: code and quote backgrounds behind it, task checkboxes and callout icons
 * over it.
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
 * Each fenced code block's background, behind its whole lines from fence to fence: shading only the characters leaves a
 * ragged edge.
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
