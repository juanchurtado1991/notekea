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

/** Links with text of their own, and bare addresses with and without `<` and `>`. */
private val LINKS = setOf(
    GFMTokenTypes.GFM_AUTOLINK,
    MarkdownElementTypes.AUTOLINK,
    MarkdownElementTypes.INLINE_LINK
)

/** Nodes whose links are not edited: a picture, or the text or address of another link. */
private val HOLDERS = setOf(
    MarkdownElementTypes.AUTOLINK,
    MarkdownElementTypes.IMAGE,
    MarkdownElementTypes.LINK_DESTINATION,
    MarkdownElementTypes.LINK_TEXT
)
private const val PREVIEW_TEXT = "See [the recipe](https://example.com)."

/**
 * A paragraph or heading as the renderer draws it, with an edit button for each of its links; a list item's text starts
 * with its [prefix] marks, under [overlay].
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
    prefix: AnnotatedString = AnnotatedString(""),
    overlay: @Composable (TextLayoutResult) -> Unit = {}
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val settings = annotatorSettings()

    val written = buildAnnotatedString {
        pushStyle(style.toSpanStyle())
        pushStyle(titleStyle)
        append(prefix)

        textNode?.let {
            buildMarkdownAnnotatedString(content, it, settings)
        }

        pop()
        pop()
    }

    val shown = linksOf(layout, editing.isEditable)

    fun edit(link: IntRange) {
        val links = linkNodes(node, content, editing)

        val own = links.filter {
            it.startOffset in node.startOffset until node.endOffset
        }

        val index = shown.indexOf(link)

        // Which link was chosen is known only while the text shows one for each the note writes.
        val isKnown = index in own.indices && own.size == shown.size

        if (isKnown) {
            editing.onEdit(links.indexOf(own[index]), links.size)
        }
    }

    LinkEditArea(
        { layout },
        { position ->
            layout?.let { linkAt(it, shown, position) }
        },
        { edit(it) },
        modifier.fillMaxWidth()
    ) {
        MarkdownText(
            written,
            node,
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

/** The character ranges of every editable link in the laid out [text]. */
private fun linksOf(text: TextLayoutResult?, isEditable: (String) -> Boolean): List<IntRange> {
    val shown = text?.layoutInput?.text ?: return emptyList()

    return shown
        .getLinkAnnotations(start = 0, end = shown.length)
        .filter { range ->
            val address = (range.item as? LinkAnnotation.Url)?.url
            val linkText = shown.substring(range.start, range.end)

            address != null &&
                WebAddress.isEditable(address, linkText) &&
                isEditable(address) &&
                range.end > range.start
        }.sortedBy { it.start }
        .map {
            it.start until it.end
        }
}

private fun linkAt(layout: TextLayoutResult, links: List<IntRange>, at: Offset): IntRange? {
    val line = layout.getLineForVerticalPosition(at.y)

    val isOnText = at.y <= layout.getLineBottom(line) &&
        at.x <= layout.getLineRight(line)

    if (!isOnText) return null

    return links.firstOrNull { link ->
        link.any {
            it < layout.layoutInput.text.length && at in layout.getBoundingBox(it)
        }
    }
}

/** The links of [node]'s document, in text order, as [linksOf] takes them. */
private fun linkNodes(node: ASTNode, content: String, editing: LinkEditing): List<ASTNode> =
    nodesOf(node = node, types = LINKS).filter { link ->
        val (address, text) = partsOf(link, content)

        link.parent?.type !in HOLDERS &&
            WebAddress.isEditable(address, text) &&
            editing.isEditable(address)
    }

/** Where [link] leads and the text it shows; both are the address for a bare one. */
private fun partsOf(link: ASTNode, content: String): Pair<String, String> {
    if (link.type != MarkdownElementTypes.INLINE_LINK) {
        val alone = MarkdownPatterns.unbracketed(
            link.getTextInNode(content).toString()
        )

        return alone to alone
    }

    val address = link
        .findChildOfType(MarkdownElementTypes.LINK_DESTINATION)
        ?.getTextInNode(allFileText = content)
        ?.toString()

    val text = link
        .findChildOfType(MarkdownElementTypes.LINK_TEXT)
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
            PREVIEW_TEXT,
            isSelectable = false,
            linkEditing = LinkEditing(
                { true },
                { _, _ -> }
            )
        )
    }
}
