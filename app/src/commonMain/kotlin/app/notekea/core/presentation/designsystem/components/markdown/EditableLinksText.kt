package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import com.mikepenz.markdown.annotator.annotatorSettings
import com.mikepenz.markdown.annotator.buildMarkdownAnnotatedString
import com.mikepenz.markdown.compose.LocalMarkdownExtendedSpans
import com.mikepenz.markdown.compose.elements.MarkdownText
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.findChildOfType
import org.intellij.markdown.ast.getTextInNode
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

/** A link with a text of its own, and an address alone, with and without `<` and `>` around it. */
private val LINKS = setOf(
    GFMTokenTypes.GFM_AUTOLINK,
    MarkdownElementTypes.AUTOLINK,
    MarkdownElementTypes.INLINE_LINK
)

/** What a link in is not one to edit: a picture, or the text or the address of another link. */
private val HOLDERS = setOf(
    MarkdownElementTypes.AUTOLINK,
    MarkdownElementTypes.IMAGE,
    MarkdownElementTypes.LINK_DESTINATION,
    MarkdownElementTypes.LINK_TEXT
)
private const val PREVIEW_TEXT = "See [the recipe](https://example.com)."

/**
 * A paragraph or a heading ([textNode] of [node], a title's text without its marks, in [titleStyle]) as the renderer
 * draws it, with the button that edits each of its links ([editing]). A list item's starts with its marks, [prefix],
 * and what goes over them is drawn by [overlay], with the text's layout.
 */
@Composable
internal fun EditableLinksText(
    content: String,
    node: ASTNode,
    style: TextStyle,
    editing: LinkEditing,
    modifier: Modifier = Modifier,
    textNode: ASTNode? = node,
    titleStyle: SpanStyle = SpanStyle(),
    prefix: AnnotatedString = AnnotatedString(text = ""),
    overlay: @Composable (TextLayoutResult) -> Unit = {}
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(value = null) }
    val settings = annotatorSettings()

    val written = buildAnnotatedString {
        pushStyle(style = style.toSpanStyle())
        pushStyle(style = titleStyle)
        append(text = prefix)

        textNode?.let {
            buildMarkdownAnnotatedString(content = content, node = it, annotatorSettings = settings)
        }

        pop()
        pop()
    }

    val shown = linksOf(text = layout, isEditable = editing.isEditable)

    fun edit(link: IntRange) {
        val links = linkNodes(node = node, content = content, editing = editing)

        val own = links.filter {
            it.startOffset in node.startOffset until node.endOffset
        }

        val index = shown.indexOf(element = link)

        // Which link was chosen is known only while the text shows one for each the note writes.
        val isKnown = index in own.indices && own.size == shown.size

        if (isKnown) {
            editing.onEdit(links.indexOf(element = own[index]), links.size)
        }
    }

    LinkEditArea(
        layout = { layout },
        linkAt = { position ->
            layout?.let { linkAt(layout = it, links = shown, at = position) }
        },
        onEdit = { edit(link = it) },
        modifier = modifier.fillMaxWidth()
    ) {
        MarkdownText(
            content = written,
            node = node,
            style = style,
            onTextLayout = { result, _ -> layout = result },
            sourceContent = content,
            extendedSpans = LocalMarkdownExtendedSpans.current.extendedSpans?.invoke()
        )

        WithText {
            layout?.let { overlay(it) }
        }
    }
}

/** The characters of every link of the laid out [text] that can be edited. */
private fun linksOf(text: TextLayoutResult?, isEditable: (String) -> Boolean): List<IntRange> {
    val shown = text?.layoutInput?.text ?: return emptyList()

    return shown
        .getLinkAnnotations(start = 0, end = shown.length)
        .filter { range ->
            val address = (range.item as? LinkAnnotation.Url)?.url
            val linkText = shown.substring(startIndex = range.start, endIndex = range.end)

            address != null &&
                WebAddress.isEditable(address = address, text = linkText) &&
                isEditable(address) &&
                range.end > range.start
        }
        .sortedBy { it.start }
        .map {
            it.start until it.end
        }
}

private fun linkAt(layout: TextLayoutResult, links: List<IntRange>, at: Offset): IntRange? {
    val line = layout.getLineForVerticalPosition(vertical = at.y)

    val isOnText = at.y <= layout.getLineBottom(lineIndex = line) &&
        at.x <= layout.getLineRight(lineIndex = line)

    if (!isOnText) return null

    return links.firstOrNull { link ->
        link.any {
            it < layout.layoutInput.text.length && at in layout.getBoundingBox(offset = it)
        }
    }
}

/** The links written in the document [node] is in, in the text's order, as [linksOf] takes them. */
private fun linkNodes(node: ASTNode, content: String, editing: LinkEditing): List<ASTNode> =
    nodesOf(node = node, types = LINKS).filter { link ->
        val (address, text) = partsOf(link = link, content = content)

        link.parent?.type !in HOLDERS &&
            WebAddress.isEditable(address = address, text = text) &&
            editing.isEditable(address)
    }

/** Where [link] leads and the text it shows: the same for an address alone. */
private fun partsOf(link: ASTNode, content: String): Pair<String, String> {
    if (link.type != MarkdownElementTypes.INLINE_LINK) {
        val alone = MarkdownPatterns.unbracketed(
            written = link.getTextInNode(allFileText = content).toString()
        )

        return alone to alone
    }

    val address = link
        .findChildOfType(type = MarkdownElementTypes.LINK_DESTINATION)
        ?.getTextInNode(allFileText = content)
        ?.toString()

    val text = link
        .findChildOfType(type = MarkdownElementTypes.LINK_TEXT)
        ?.getTextInNode(allFileText = content)
        ?.toString()
        ?.removeSurrounding(prefix = "[", suffix = "]")

    return address.orEmpty() to text.orEmpty()
}

@Preview
@Composable
private fun EditableLinksTextPreview() {
    NotekeaPreviewThemes {
        NotekeaMarkdown(
            content = PREVIEW_TEXT,
            isSelectable = false,
            linkEditing = LinkEditing(
                isEditable = { true },
                onEdit = { _, _ -> }
            )
        )
    }
}
