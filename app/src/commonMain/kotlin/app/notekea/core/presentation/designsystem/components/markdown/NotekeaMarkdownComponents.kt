package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import app.notekea.core.domain.markdown.ReadingMarkdown
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.editor_task
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownBulletList
import com.mikepenz.markdown.compose.elements.MarkdownCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownDivider
import com.mikepenz.markdown.compose.elements.MarkdownHeader
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCode
import com.mikepenz.markdown.compose.elements.MarkdownOrderedList
import com.mikepenz.markdown.compose.elements.MarkdownParagraph
import com.mikepenz.markdown.compose.elements.listDepth
import com.mikepenz.markdown.m3.elements.MarkdownCheckBox
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.SyntaxThemes
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.findChildOfType
import org.intellij.markdown.ast.getTextInNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import org.jetbrains.compose.resources.stringResource

private const val DONE_STATE = 'x'

/** A longer code takes long enough to color to hold a frame. */
private const val MAX_CODE_AT_ONCE = 4_000
private val NO_LINK_EDITING = LinkEditing(
    isEditable = { false },
    onEdit = { _, _ -> }
)

/**
 * How Notekea draws Markdown: code colored by language without the `>` marks of the quotes around it, checkboxes,
 * callouts as cards, and tables with their columns lined up ([NotekeaMarkdownTable]).
 */
internal fun notekeaMarkdownComponents(
    readingMarkdown: ReadingMarkdown,
    isDark: Boolean,
    isAsWritten: Boolean,
    onTaskClick: ((index: Int, count: Int) -> Unit)?,
    linkEditing: LinkEditing?
) = markdownComponents(
    paragraph = {
        if (linkEditing == null) {
            MarkdownParagraph(it.content, it.node, style = it.typography.paragraph)
        } else {
            EditableLinksText(it.content, it.node, it.typography.paragraph, linkEditing)
        }
    },
    heading1 = { Title(model = it, style = it.typography.h1, linkEditing = linkEditing) },
    heading2 = { Title(model = it, style = it.typography.h2, linkEditing = linkEditing) },
    heading3 = { Title(model = it, style = it.typography.h3, linkEditing = linkEditing) },
    heading4 = { Title(model = it, style = it.typography.h4, linkEditing = linkEditing) },
    heading5 = { Title(model = it, style = it.typography.h5, linkEditing = linkEditing) },
    heading6 = { Title(model = it, style = it.typography.h6, linkEditing = linkEditing) },
    codeBlock = {
        val depth = quoteDepth(node = it.node)

        MarkdownCodeBlock(it.content, it.node, it.typography.code) { code, language, style ->
            val unquoted = readingMarkdown.unquoted(code = code, depth = depth)
            HighlightedCode(unquoted, style, isDark, isAtOnce = isAsWritten, language = language)
        }
    },
    codeFence = {
        val depth = quoteDepth(node = it.node)

        MarkdownCodeFence(it.content, it.node, it.typography.code) { code, language, style ->
            val unquoted = readingMarkdown.unquoted(code = code, depth = depth)
            HighlightedCode(unquoted, style, isDark, isAtOnce = isAsWritten, language = language)
        }
    },
    checkbox = {
        if (onTaskClick == null) {
            MarkdownCheckBox(it.content, it.node, it.typography.text)
        } else {
            TaskBox(
                content = it.content,
                node = it.node,
                lineHeight = it.typography.text.lineHeight,
                onClick = onTaskClick
            )
        }
    },
    blockQuote = { MarkdownQuoteOrCallout(it.content, it.node, isAsWritten = isAsWritten) },
    alert = { MarkdownQuoteOrCallout(it.content, it.node, isAsWritten = isAsWritten) },
    orderedList = { List(it, isAsWritten, linkEditing, onTaskClick) },
    unorderedList = { List(it, isAsWritten, linkEditing, onTaskClick) },
    horizontalRule = {
        if (isAsWritten) Divider(lineHeight = it.typography.text.lineHeight) else MarkdownDivider()
    },
    table = {
        NotekeaMarkdownTable(content = it.content, node = it.node, style = it.typography.table)
    }
)

/** A list as the editor's field writes it when [isAsWritten], and otherwise as the renderer draws it. */
@Composable
private fun List(
    model: MarkdownComponentModel,
    isAsWritten: Boolean,
    linkEditing: LinkEditing?,
    onTaskClick: ((index: Int, count: Int) -> Unit)?
) {
    val depth = model.listDepth

    if (isAsWritten) {
        NotekeaMarkdownList(
            content = model.content,
            node = model.node,
            style = model.typography.text,
            linkEditing = linkEditing ?: NO_LINK_EDITING,
            onTaskClick = onTaskClick ?: { _, _ -> }
        )
    } else if (model.node.type == MarkdownElementTypes.ORDERED_LIST) {
        MarkdownOrderedList(model.content, model.node, model.typography.ordered, depth = depth)
    } else {
        MarkdownBulletList(model.content, model.node, model.typography.bullet, depth = depth)
    }
}

/** A divider in the middle of a line as tall as a text's, the one its `---` takes in the editor's field. */
@Composable
private fun Divider(lineHeight: TextUnit) {
    val height = with(LocalDensity.current) { lineHeight.toDp() }

    Box(
        modifier = Modifier.height(height = height),
        contentAlignment = Alignment.Center
    ) { MarkdownDivider(modifier = Modifier.fillMaxWidth()) }
}

/** A heading of the note as the renderer draws it, its links edited by their button ([linkEditing]). */
@Composable
private fun Title(model: MarkdownComponentModel, style: TextStyle, linkEditing: LinkEditing?) {
    val text = model.node.findChildOfType(type = MarkdownTokenTypes.ATX_CONTENT)

    if (linkEditing == null || text == null) {
        MarkdownHeader(content = model.content, node = model.node, style = style)
    } else {
        EditableLinksText(
            content = model.content,
            node = model.node,
            // The text's own line, as the editor's field writes a title in it.
            style = model.typography.paragraph,
            editing = linkEditing,
            modifier = Modifier.semantics { heading() },
            textNode = text,
            titleStyle = SpanStyle(fontSize = style.fontSize, fontWeight = FontWeight.SemiBold)
        )
    }
}

/**
 * A task's checkbox that takes clicks, at the middle of its text's first line, [lineHeight] tall: [onClick] gets
 * which checkbox of the content it is, and how many there are.
 */
@Composable
private fun TaskBox(
    content: String,
    node: ASTNode,
    lineHeight: TextUnit,
    onClick: (index: Int, count: Int) -> Unit
) {
    val boxes = remember(node) { nodesOf(node = node, types = setOf(GFMTokenTypes.CHECK_BOX)) }

    val isDone = node
        .getTextInNode(allFileText = content)
        .contains(char = DONE_STATE, ignoreCase = true)

    val line = with(LocalDensity.current) { lineHeight.toDp() }

    Box(
        modifier = Modifier
            .height(height = line)
            .padding(end = NotekeaDimensions.SpacingXs),
        contentAlignment = Alignment.Center
    ) {
        NotekeaCheckbox(
            checked = isDone,
            onClick = { onClick(boxes.indexOf(element = node), boxes.size) },
            label = stringResource(resource = Res.string.editor_task),
            modifier = Modifier.pointerHoverIcon(icon = PointerIcon.Hand)
        )
    }
}

/**
 * One code block colored by language, with a builder of its own: it is mutable, and shared by two blocks or texts it
 * gives color ranges past the end of the code, which crashed the app. A short one of the editor is colored [isAtOnce],
 * or it would lose its colors for a frame each time the cursor enters it.
 */
@Composable
private fun HighlightedCode(
    code: String,
    style: TextStyle,
    isDark: Boolean,
    isAtOnce: Boolean,
    language: String?
) {
    val highlights = remember(code, isDark) {
        Highlights.Builder().theme(SyntaxThemes.default(darkMode = isDark))
    }

    MarkdownHighlightedCode(
        code = code,
        language = language,
        style = style,
        highlightsBuilder = highlights,
        immediate = isAtOnce && code.length <= MAX_CODE_AT_ONCE
    )
}

/** How many quotes or callouts hold [node]: the renderer leaves that many `>` marks in a code block's lines. */
private fun quoteDepth(node: ASTNode): Int = generateSequence(seed = node.parent) {
    it.parent
}.count {
    it.type == MarkdownElementTypes.BLOCK_QUOTE || it.type == GFMElementTypes.ALERT
}
