package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.markdown.CalloutFold
import app.notekea.core.domain.markdown.CalloutKind
import app.notekea.core.domain.markdown.CalloutParser
import app.notekea.core.domain.markdown.ReadingMarkdown
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import com.mikepenz.markdown.compose.LocalMarkdownComponents
import com.mikepenz.markdown.compose.LocalMarkdownTypography
import com.mikepenz.markdown.compose.MarkdownElement
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.getTextInNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

private const val PREVIEW_MARKDOWN =
    "> [!tip] Soak the beans\n>\n> Overnight, in plenty of water.\n\n" +
        "> [!warning]- Hot oil\n>\n> Never add water.\n\n> A plain quote.\n"
private const val PREVIEW_WIDTH_DP = 480

/** The width of a plain quote's bar, here and behind its text in the editor. */
internal const val QUOTE_BAR_DP = 3

/** Quotes inside a quote, drawn by [MarkdownQuoteOrCallout] again: plain ones and GitHub-style alerts. */
private val QUOTES = setOf(MarkdownElementTypes.BLOCK_QUOTE, GFMElementTypes.ALERT)

/** What a quote holds besides its blocks: line ends and the `>` marks. */
private val QUOTE_MARKS = setOf(MarkdownTokenTypes.EOL, MarkdownTokenTypes.BLOCK_QUOTE)

/**
 * A Markdown quote in [NotekeaMarkdown]: an Obsidian callout (`> [!type]`) when its first paragraph is a callout
 * header, drawn as a [NotekeaCallout] that folds with `-` / `+`; otherwise a plain quote with a bar, at any depth. The
 * header must be a paragraph of its own, as [ReadingMarkdown] leaves it; GitHub-style alerts are drawn as callouts too.
 */
@Composable
internal fun MarkdownQuoteOrCallout(content: String, node: ASTNode, isAsWritten: Boolean = false) {
    val parser = remember { CalloutParser() }

    // The header is the first paragraph, or the title token of a GitHub-style alert (`> [!NOTE]` with no title).
    val headerNode = node.children.firstOrNull {
        it.type == MarkdownElementTypes.PARAGRAPH || it.type == GFMTokenTypes.ALERT_TITLE
    }

    val header = headerNode?.let { parser.header(line = it.getTextInNode(content).toString()) }

    if (header == null) {
        val bar = MaterialTheme.colorScheme.outline

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        color = bar,
                        size = Size(
                            width = QUOTE_BAR_DP.dp.toPx(),
                            height = size.height
                        )
                    )
                }
                .padding(start = NotekeaDimensions.SpacingM)
        ) { QuoteChildren(content, node, skipped = null, isAsWritten = isAsWritten) }

        return
    }

    var isExpanded by remember(node.startOffset) {
        mutableStateOf(
            value =
            header.fold != CalloutFold.COLLAPSED
        )
    }

    val onToggle = if (header.fold == CalloutFold.NONE) {
        null
    } else {
        (
            { isExpanded = !isExpanded }
            )
    }

    NotekeaCallout(
        title = header.title,
        icon = calloutIcon(kind = header.kind),
        color = calloutColor(kind = header.kind, colors = MaterialTheme.colorScheme),
        isExpanded = isExpanded,
        onToggle = onToggle,
        gap = if (isAsWritten) 0.dp else NotekeaDimensions.SpacingS
    ) { QuoteChildren(content, node, skipped = headerNode, isAsWritten = isAsWritten) }
}

/**
 * The blocks of a quote, without its `>` marks and the [skipped] header; nested quotes recurse. They are a little
 * apart, or as many empty lines as the note has between them when [isAsWritten].
 */
@Composable
private fun QuoteChildren(content: String, node: ASTNode, isAsWritten: Boolean, skipped: ASTNode?) {
    val components = LocalMarkdownComponents.current
    val style = LocalMarkdownTypography.current.text
    val gap = if (isAsWritten) 0.dp else NotekeaDimensions.SpacingS

    val blocks = node.children.filter {
        it !== skipped && it.type !in QUOTE_MARKS
    }

    Column(verticalArrangement = Arrangement.spacedBy(space = gap)) {
        blocks.forEachIndexed { index, child ->
            key(child.startOffset) {
                // The line [ReadingMarkdown] adds after a callout's header is not the note's.
                val isFirst = index == 0

                if (isAsWritten && !isFirst) {
                    BlankLines(node = child, content = content, style = style)
                }

                when {
                    child.type in QUOTES -> {
                        MarkdownQuoteOrCallout(content, node = child, isAsWritten = isAsWritten)
                    }

                    else -> {
                        MarkdownElement(
                            node = child,
                            components = components,
                            content = content,
                            includeSpacer = false
                        )
                    }
                }
            }
        }
    }
}

/** Callouts are colored by how much they ask for attention; the icon tells the type apart. */
internal fun calloutColor(kind: CalloutKind, colors: ColorScheme): Color = when (kind) {
    CalloutKind.WARNING -> colors.tertiary
    CalloutKind.DANGER, CalloutKind.FAILURE, CalloutKind.BUG -> colors.error
    CalloutKind.QUOTE -> colors.onSurfaceVariant
    else -> colors.primary
}

/** The icon of a callout [kind], in a drawn note and in the editor toolbar's Callout menu. */
fun calloutIcon(kind: CalloutKind): ImageVector = when (kind) {
    CalloutKind.NOTE -> NotekeaIcons.CalloutNote
    CalloutKind.ABSTRACT -> NotekeaIcons.CalloutAbstract
    CalloutKind.INFO -> NotekeaIcons.CalloutInfo
    CalloutKind.TODO -> NotekeaIcons.CalloutTodo
    CalloutKind.TIP -> NotekeaIcons.CalloutTip
    CalloutKind.SUCCESS -> NotekeaIcons.CalloutSuccess
    CalloutKind.QUESTION -> NotekeaIcons.CalloutQuestion
    CalloutKind.WARNING -> NotekeaIcons.CalloutWarning
    CalloutKind.FAILURE -> NotekeaIcons.CalloutFailure
    CalloutKind.DANGER -> NotekeaIcons.CalloutDanger
    CalloutKind.BUG -> NotekeaIcons.CalloutBug
    CalloutKind.EXAMPLE -> NotekeaIcons.CalloutExample
    CalloutKind.QUOTE -> NotekeaIcons.CalloutQuote
}

@Preview
@Composable
private fun MarkdownQuoteOrCalloutPreview() {
    NotekeaPreviewThemes {
        NotekeaMarkdown(
            content = PREVIEW_MARKDOWN,
            modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)
        )
    }
}
