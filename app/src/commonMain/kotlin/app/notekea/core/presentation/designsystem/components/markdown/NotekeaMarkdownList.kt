package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.ListGlyphs
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import com.mikepenz.markdown.compose.LocalMarkdownComponents
import com.mikepenz.markdown.compose.MarkdownElement
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

private const val DONE_STATE = 'x'
private const val PREVIEW_LIST = "- One\n  - Two\n- [x] Three\n"

/** What an item holds besides its blocks. */
private val ITEM_MARKS = setOf(
    GFMTokenTypes.CHECK_BOX,
    MarkdownTokenTypes.EOL,
    MarkdownTokenTypes.LIST_BULLET,
    MarkdownTokenTypes.LIST_NUMBER,
    MarkdownTokenTypes.WHITE_SPACE
)

/**
 * The list [node] of a note's block, each item's marks at the start of its text as the editor's field writes them
 * ([ListGlyphs]), so no line moves when the cursor enters it. [onTaskClick] gets which task box, of how many.
 */
@Composable
internal fun NotekeaMarkdownList(
    content: String,
    node: ASTNode,
    style: TextStyle,
    linkEditing: LinkEditing,
    onTaskClick: (index: Int, count: Int) -> Unit
) {
    val items = node.children.filter { it.type == MarkdownElementTypes.LIST_ITEM }

    Column(Modifier.fillMaxWidth()) {
        items.forEachIndexed { index, item ->
            key(item.startOffset) {
                if (index > 0) BlankLines(item, content, style)

                ListItem(
                    content,
                    item,
                    style,
                    linkEditing,
                    onTaskClick
                )
            }
        }
    }
}

@Composable
private fun ListItem(
    content: String,
    item: ASTNode,
    style: TextStyle,
    linkEditing: LinkEditing,
    onTaskClick: (index: Int, count: Int) -> Unit
) {
    val components = LocalMarkdownComponents.current

    val blocks = item.children.filter {
        it.type !in ITEM_MARKS
    }

    val text = blocks.firstOrNull()?.takeIf { it.type == MarkdownElementTypes.PARAGRAPH }
    val marks = marksOf(content, item)
    val boxStart = ListGlyphs.boxIn(marks)

    fun toggle() {
        val boxes = nodesOf(item, setOf(GFMTokenTypes.CHECK_BOX))
        val own = item.children.first { it.type == GFMTokenTypes.CHECK_BOX }
        onTaskClick(boxes.indexOf(own), boxes.size)
    }

    EditableLinksText(
        content,
        text ?: item,
        style,
        linkEditing,
        textNode = text,
        prefix = prefixOf(marks, boxStart)
    ) { layout ->
        if (boxStart != null) {
            TaskBoxOver(
                layout,
                boxStart,
                marks[boxStart + 1] == DONE_STATE,
                { toggle() }
            )
        }
    }

    blocks
        .filter {
            it !== text
        }.forEach { block ->
            key(block.startOffset) {
                BlankLines(block, content, style)

                MarkdownElement(
                    block,
                    components,
                    content,
                    false
                )
            }
        }
}

/** The marks of [item]'s line, as they are shown. */
private fun marksOf(content: String, item: ASTNode): String {
    val before = content.substring(0, item.startOffset)
    val start = before.lastIndexOf(char = NEW_LINE_CHAR) + 1
    val line = content.substring(startIndex = start).substringBefore(NEW_LINE_CHAR)

    return ListGlyphs.of(
        line.replaceFirst(MarkdownSyntax.QUOTE_MARKS, "")
    )
}

/** [marks] with a task's brackets unseen, under its checkbox. */
private fun prefixOf(marks: String, boxStart: Int?): AnnotatedString = buildAnnotatedString {
    if (boxStart == null) {
        append(marks)
    } else {
        withStyle(SpanStyle(Color.Transparent)) { append(marks) }
    }
}

/** The empty lines before [node], as tall as the editor's field writes them. */
@Composable
internal fun BlankLines(node: ASTNode, content: String, style: TextStyle) {
    val lines = blankLinesBefore(node, content)
    if (lines == 0) return
    val height = with(LocalDensity.current) { style.lineHeight.toDp() }
    Spacer(Modifier.height(height * lines))
}

@Preview
@Composable
private fun NotekeaMarkdownListPreview() {
    NotekeaPreviewThemes {
        NotekeaMarkdown(PREVIEW_LIST, isSelectable = false, isAsWritten = true)
    }
}

@Preview
@Composable
private fun BlankLinesPreview() {
    NotekeaPreviewThemes {
        NotekeaMarkdown("- One\n\n- Two", isSelectable = false, isAsWritten = true)
    }
}
