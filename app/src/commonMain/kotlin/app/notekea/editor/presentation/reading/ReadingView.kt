package app.notekea.editor.presentation.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.percentDecoded
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.core.presentation.designsystem.components.attachments.ScaledBitmapPainter
import app.notekea.core.presentation.designsystem.components.attachments.attachmentImageSize
import app.notekea.core.presentation.designsystem.components.markdown.LinkEditing
import app.notekea.core.presentation.designsystem.components.markdown.NotekeaMarkdown
import app.notekea.core.presentation.designsystem.components.markdown.TextMarks
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.LocalLinkOpening
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.domain.PieceText
import app.notekea.editor.presentation.attachments.AttachmentBlock
import app.notekea.editor.presentation.attachments.AttachmentView
import app.notekea.editor.presentation.markdown.MarkdownHighlighter
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.view.LocalQueryBlock

/**
 * The note rendered, with wiki links and tags as links and embedded files in place; each heading starts a piece. With
 * [isSelectable] off a click is the editor's, and with [isTextShown] off only files and query blocks are drawn.
 */
@Composable
fun ReadingView(
    text: String,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier = Modifier,
    marks: TextMarks? = null,
    isSelectable: Boolean = true,
    isTextShown: Boolean = true,
    textStart: Int = 0
) {
    val readLinks = remember { ReadModeLinks() }

    val segments = remember(text, attachments, textStart, isTextShown) {
        ReadingSegment
            .of(
                text = text,
                attachments = attachments,
                headings = OutlineFinder().headings(text),
                offset = textStart
            ).filter {
                isTextShown || it !is ReadingSegment.Markdown
            }
    }

    if (segments.isEmpty()) return

    val openOutside = LocalLinkOpening.current
    val density = LocalDensity.current

    val imagePainter = remember(attachments, density) {
        { address: String ->
            inlineImage(
                address,
                attachments,
                readLinks,
                density
            )
        }
    }

    val onLinkClick = { uri: String ->
        when (val link = readLinks.classify(uri)) {
            is ReadLink.External -> openOutside(link.uri)
            null -> Unit
            else -> openLink(link, attachments, onIntent)
        }
    }

    Column(
        modifier,
        Arrangement.spacedBy(NotekeaDimensions.SpacingM)
    ) {
        segments.forEach { segment ->
            when (segment) {
                is ReadingSegment.Markdown -> {
                    NotekeaMarkdown(
                        remember(segment.text) { readLinks.prepare(segment.text) },
                        onLinkClick = onLinkClick,
                        marks = marks,
                        isSelectable = isSelectable,
                        imagePainter = imagePainter,
                        onTaskClick = taskClicks(
                            segment = segment,
                            textStart = textStart,
                            onIntent = onIntent
                        ).takeUnless { isSelectable },
                        linkEditing = remember(segment, textStart, onIntent, isSelectable) {
                            linkEdits(
                                segment = segment,
                                textStart = textStart,
                                readLinks = readLinks,
                                onIntent = onIntent
                            ).takeUnless { isSelectable }
                        },
                        // A block of the editor stays as it is when the cursor enters it.
                        isAsWritten = !isSelectable
                    )
                }

                is ReadingSegment.Attachment -> {
                    AttachmentBlock(segment.view, onIntent)
                }

                is ReadingSegment.Query -> {
                    QuerySegment(segment)
                }
            }
        }
    }
}

/**
 * Toggles the clicked task where it is in the note. The renderer counts the checkboxes it draws; when the text holds
 * another number of tasks (a task in indented code), the clicked one is unknown and nothing is toggled.
 */
internal fun taskClicks(
    segment: ReadingSegment.Markdown,
    textStart: Int,
    onIntent: (EditorIntent) -> Unit
): (Int, Int) -> Unit = { index, count ->
    val tasks = TaskFinder().tasks(segment.text)

    // The segment's own start, never a search for its text: an earlier segment with the same text would get the
    // click.
    if (tasks.size == count) {
        val stateIndex = textStart + segment.start + tasks[index].stateIndex
        onIntent(EditorIntent.OnTaskToggle(stateIndex))
    }
}

/**
 * The links of [segment] a button edits: those to a note or an address, found by their place among them, as
 * [taskClicks] finds a task. Tags, inline files and links to a heading of the same note are edited as text.
 */
private fun linkEdits(
    segment: ReadingSegment.Markdown,
    textStart: Int,
    readLinks: ReadModeLinks,
    onIntent: (EditorIntent) -> Unit
): LinkEditing {
    fun edit(index: Int, count: Int) {
        val links = MarkdownHighlighter()
            .read(text = segment.text)
            .elements
            .sortedBy { it.start }
            .filter {
                val written = segment.text.substring(it.start, it.end)
                val link = PieceText.read(written = written) as? PieceContent.Link

                val isOfButton = link != null && link.hasButton

                isOfButton &&
                    readLinks.linkOf(written = written) != null
            }

        if (links.size == count) {
            val start = textStart + segment.start
            val link = links[index]

            onIntent(
                EditorIntent.OnPieceEdit(start + link.start until start + link.end)
            )
        }
    }

    return LinkEditing(
        { address ->
            when (readLinks.classify(address)) {
                is ReadLink.Note, is ReadLink.External -> true
                else -> false
            }
        },
        { index, count -> edit(index, count) }
    )
}

/** A query block as [LocalQueryBlock] draws it, or its code without one. */
@Composable
private fun QuerySegment(segment: ReadingSegment.Query) {
    val block = LocalQueryBlock.current

    if (block == null) {
        NotekeaMarkdown(segment.source)
    } else {
        block(segment.text, segment.source)
    }
}

/**
 * An image inside a paragraph or table cell, from the picture already read for its embed, at the note's width or its
 * own, at most [MAX_INLINE_WIDTH_DP]; null when not ready.
 */
private fun inlineImage(
    address: String,
    attachments: List<AttachmentView>,
    readLinks: ReadModeLinks,
    density: Density
): Painter? {
    val (target, width) = if (address.startsWith(ReadModeLinks.FILE_SCHEME)) {
        readLinks.fileOf(address)
    } else {
        percentDecoded(target = address) to null
    }

    val image = attachments
        .filterIsInstance<AttachmentView.File>()
        .firstOrNull {
            it.embed.target == target && it.kind == AttachmentKind.IMAGE
        }?.image ?: return null

    val size = attachmentImageSize(
        image.width,
        image.height,
        MAX_INLINE_WIDTH_DP,
        width?.toFloat()
    )

    return ScaledBitmapPainter(
        image,
        Size(
            size.width * density.density,
            size.height * density.density
        )
    )
}

/** A note or a file opens, and a tag is searched. */
internal fun openLink(
    link: ReadLink,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit
) {
    when (link) {
        is ReadLink.Note -> {
            onIntent(EditorIntent.OnLinkClick(link))
        }

        is ReadLink.Tag -> {
            onIntent(EditorIntent.OnTagClick(link.name))
        }

        is ReadLink.File -> {
            openFile(link.target, attachments, onIntent)
        }

        is ReadLink.External -> {}
    }
}

/**
 * A file link in a paragraph opens its file, or offers to locate it when it is missing from the open note itself; a
 * note named as a file (`Node.js`) opens as its link does.
 */
private fun openFile(
    target: String,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit
) {
    onIntent(
        when (val view = attachments.firstOrNull { it.embed.target == target }) {
            is AttachmentView.File -> {
                EditorIntent.OnAttachmentOpen(view.path)
            }

            is AttachmentView.Missing -> {
                if (!view.isLocatable) return
                EditorIntent.OnAttachmentLocate(view.embed)
            }

            else -> {
                EditorIntent.OnLinkClick(
                    ReadLink.Note(MarkdownPatterns.noteOfTarget(target), LinkKind.WIKI)
                )
            }
        }
    )
}

@Preview
@Composable
private fun ReadingViewPreview() {
    NotekeaPreviewThemes {
        ReadingView(PREVIEW_TEXT, emptyList(), {})
    }
}

private const val MAX_INLINE_WIDTH_DP = 600f
private const val PREVIEW_TEXT = "# Arepas\n\nMix the corn flour.\n"
