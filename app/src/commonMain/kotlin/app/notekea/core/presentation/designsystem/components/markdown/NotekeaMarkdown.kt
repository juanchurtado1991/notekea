package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.markdown.ReadingMarkdown
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.LocalNotekeaCodeTextStyle
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.MarkdownAnnotator
import com.mikepenz.markdown.model.MarkdownTypography
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.model.markdownExtendedSpans
import com.mikepenz.markdown.model.markdownInlineContent
import com.mikepenz.markdown.model.markdownPadding
import com.mikepenz.markdown.model.rememberMarkdownState
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.getTextInNode

private const val BACKTICK = '`'
private const val DARK_LUMINANCE = 0.5f
private const val PREVIEW_MARKDOWN =
    "# Arepas\n\nMade with **corn flour**, see [the recipe](https://example.com).\n\n" +
        "> Rest the dough for `5 minutes`.\n\n- [x] Buy flour\n- [ ] Buy cheese\n\n```kotlin\nval servings = 6\n```\n"
private const val PREVIEW_WIDTH_DP = 520

/**
 * Markdown in the Notekea theme. [onTaskClick] gets which task box, of how many; [marks] go behind the texts, and an
 * `inline:<id>` link is [inlineContent]'s `<id>` ([InlineLinks]). [isCompact] is the interface's type scale, for a
 * panel; with [isAsWritten] every line is where the editor's text field writes it.
 */
@Composable
fun NotekeaMarkdown(
    content: String,
    modifier: Modifier = Modifier,
    onLinkClick: ((String) -> Unit)? = null,
    marks: TextMarks? = null,
    isSelectable: Boolean = true,
    imagePainter: (String) -> Painter? = { null },
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    isCompact: Boolean = false,
    onTaskClick: ((index: Int, count: Int) -> Unit)? = null,
    linkEditing: LinkEditing? = null,
    isAsWritten: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < DARK_LUMINANCE
    val systemUriHandler = LocalUriHandler.current

    val uriHandler = remember(onLinkClick, systemUriHandler) {
        onLinkClick?.let { onClick ->
            // Every clicked link goes to onLinkClick, which decides what opens (a note, or the browser).
            object : UriHandler {
                override fun openUri(uri: String) = onClick(uri)
            }
        } ?: systemUriHandler
    }

    val readingMarkdown = remember { ReadingMarkdown() }

    val prepared = remember(content) { readingMarkdown.prepare(markdown = content) }

    CompositionLocalProvider(LocalUriHandler provides uriHandler) {
        if (isSelectable) {
            SelectionContainer(modifier = modifier) {
                ThemedMarkdown(
                    content = prepared,
                    isDark = isDark,
                    imagePainter = imagePainter,
                    onTaskClick = onTaskClick,
                    linkEditing = linkEditing,
                    marks = marks,
                    inlineContent = inlineContent,
                    isCompact = isCompact,
                    isAsWritten = isAsWritten
                )
            }
        } else {
            Box(modifier = modifier) {
                ThemedMarkdown(
                    content = prepared,
                    isDark = isDark,
                    imagePainter = imagePainter,
                    onTaskClick = onTaskClick,
                    linkEditing = linkEditing,
                    marks = marks,
                    inlineContent = inlineContent,
                    isCompact = isCompact,
                    isAsWritten = isAsWritten
                )
            }
        }
    }
}

@Composable
private fun ThemedMarkdown(
    content: String,
    isDark: Boolean,
    imagePainter: (String) -> Painter?,
    inlineContent: Map<String, InlineTextContent>,
    isCompact: Boolean,
    isAsWritten: Boolean,
    onTaskClick: ((index: Int, count: Int) -> Unit)?,
    linkEditing: LinkEditing?,
    marks: TextMarks?
) {
    val colors = MaterialTheme.colorScheme
    val currentOnTaskClick by rememberUpdatedState(newValue = onTaskClick)
    val hasTaskClicks = onTaskClick != null

    val readingMarkdown = remember { ReadingMarkdown() }

    val plainAnnotator = remember { markdownAnnotator(annotate = InlineLinks::annotate) }
    val annotator = if (isAsWritten) writtenAnnotator() else plainAnnotator
    val padding = if (isAsWritten) markdownPadding(block = 0.dp) else markdownPadding()

    val images = remember(imagePainter) { NotekeaImageTransformer(painterOf = imagePainter) }

    Markdown(
        imageTransformer = images,
        markdownState = rememberMarkdownState(content = content, immediate = true),
        colors = markdownColor(
            text = colors.onSurface,
            codeBackground = colors.surfaceVariant,
            inlineCodeBackground = colors.surfaceVariant,
            dividerColor = colors.outline,
            // As the editor marks it while it is written.
            highlightText = colors.onSecondaryContainer,
            highlightBackground = colors.secondaryContainer
        ),
        typography = notekeaMarkdownTypography(isCompact = isCompact),
        modifier = Modifier.fillMaxWidth(),
        padding = padding,
        annotator = annotator,
        inlineContent = markdownInlineContent(content = inlineContent),
        extendedSpans = markdownExtendedSpans(
            extendedSpans = remember(marks) { marks?.spans() }
        ),
        components = remember(isDark, hasTaskClicks, linkEditing, isAsWritten) {
            val taskClicks = { index: Int, count: Int ->
                currentOnTaskClick?.invoke(index, count) ?: Unit
            }

            notekeaMarkdownComponents(
                readingMarkdown = readingMarkdown,
                isDark = isDark,
                onTaskClick = taskClicks.takeIf { hasTaskClicks },
                linkEditing = linkEditing,
                isAsWritten = isAsWritten
            )
        }
    )
}

/** Draws a text as the editor's field shows it: its line breaks are kept, and code has no room of its own around it. */
@Composable
private fun writtenAnnotator(): MarkdownAnnotator {
    val background = MaterialTheme.colorScheme.surfaceVariant
    val family = LocalNotekeaCodeTextStyle.current.fontFamily

    return remember(background, family) {
        val code = SpanStyle(fontFamily = family, background = background)

        markdownAnnotator(
            config = markdownAnnotatorConfig(eolAsNewLine = true),
            annotate = { content, child ->
                if (child.type == MarkdownElementTypes.CODE_SPAN) {
                    withStyle(style = code) { append(text = codeOf(content, node = child)) }
                    true
                } else {
                    InlineLinks.annotate(builder = this, content = content, child = child)
                }
            }
        )
    }
}

/** The text of a code span without the backticks at its ends. */
private fun codeOf(content: String, node: ASTNode): String {
    val written = node.getTextInNode(allFileText = content).toString()
    val mark = written.takeWhile { it == BACKTICK }
    return written.removeSurrounding(delimiter = mark)
}

/**
 * The editor's type scale (28 / 20 / 16 sp headings, 16 sp text) so a note reads the same in both modes; when
 * [isCompact] the interface's own (a chat answer), its headings only bolder.
 */
@Composable
private fun notekeaMarkdownTypography(isCompact: Boolean): MarkdownTypography {
    val typography = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    val text = if (isCompact) typography.bodyMedium else typography.bodyLarge
    val heading = text.copy(fontWeight = FontWeight.SemiBold)
    // The theme's style, loaded once: building it again would look up its font files for every segment.
    val code = LocalNotekeaCodeTextStyle.current

    val first = if (isCompact) typography.titleMedium else typography.displayMedium
    val second = if (isCompact) typography.titleMedium else typography.displaySmall
    val block = if (isCompact) code.copy(fontSize = text.fontSize) else code

    return markdownTypography(
        h1 = first,
        h2 = second,
        h3 = heading,
        h4 = heading,
        h5 = heading,
        h6 = heading,
        text = text,
        code = block,
        inlineCode = text.copy(fontFamily = code.fontFamily),
        quote = text.copy(fontStyle = FontStyle.Italic, color = colors.onSurfaceVariant),
        paragraph = text,
        ordered = text,
        bullet = text,
        list = text,
        textLink = TextLinkStyles(style = SpanStyle(color = colors.primary))
    )
}

@Preview
@Composable
private fun NotekeaMarkdownPreview() {
    NotekeaPreviewThemes {
        Box(modifier = Modifier.width(width = PREVIEW_WIDTH_DP.dp)) {
            NotekeaMarkdown(content = PREVIEW_MARKDOWN)
        }
    }
}
