package app.notekea.editor.presentation.attachments

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaAttachmentImage
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaDocumentCard
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaEmbeddedNote
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaFileChip
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaMissingFile
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaVideoCard
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.LocalChartPicture
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.EmbedKind
import app.notekea.editor.domain.FilesShownHere
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.reading.ReadLink
import app.notekea.editor.presentation.reading.ReadingView
import app.notekea.editor.presentation.view.EmbedNoticeBlock
import app.notekea.resources.Res
import app.notekea.resources.attachment_locate
import app.notekea.resources.attachment_missing
import app.notekea.resources.attachment_open_hint
import app.notekea.resources.attachment_tab_hint
import app.notekea.resources.embedded_note_open
import app.notekea.resources.video_local_subtitle
import app.notekea.resources.video_play
import app.notekea.resources.video_youtube
import app.notekea.resources.video_youtube_untitled
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One embedded file as the note shows it: a picture, a chart, a file chip, a missing file with Locate…, or an embedded
 * note; a note that cannot be shown says why.
 */
@Composable
fun AttachmentBlock(
    view: AttachmentView,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val image = view.image
    val path = view.path
    val noteText = view.noteText
    val problem = view.problem

    when {
        problem != null -> {
            EmbedNoticeBlock(
                view,
                problem,
                onIntent,
                modifier
            )
        }

        path != null && noteText != null -> {
            EmbeddedNote(
                path,
                view.embed.target,
                noteText,
                view.nested,
                onIntent,
                modifier
            )
        }

        view.youTubeId != null -> {
            YouTubeEmbed(
                view.youTubeId,
                title = view.embed.label,
                thumbnail = view.image,
                modifier = modifier
            )
        }

        path != null && view.location != null -> {
            VideoEmbed(
                path,
                thumbnail = view.image,
                onIntent = onIntent,
                modifier = modifier
            )
        }

        view.isPicture && image != null -> {
            NotekeaAttachmentImage(
                image,
                view.embed.label ?: view.embed.target,
                modifier,
                view.embed.width?.dp
            )
        }

        path != null -> {
            FileBlock(path, view, onIntent, modifier)
        }

        else -> {
            NotekeaMissingFile(
                stringResource(Res.string.attachment_missing),
                view.embed.target,
                stringResource(Res.string.attachment_locate),
                { onIntent(EditorIntent.OnAttachmentLocate(view.embed)) },
                modifier
            )
        }
    }
}

/** A YouTube video card that opens the video in the browser; showing it never uses the network, only a click does. */
@Composable
private fun YouTubeEmbed(id: String, modifier: Modifier, title: String?, thumbnail: ImageBitmap?) {
    val browser = LocalUriHandler.current
    val shown = title ?: stringResource(Res.string.video_youtube_untitled)

    NotekeaVideoCard(
        shown,
        stringResource(Res.string.video_youtube),
        stringResource(Res.string.video_play),
        { browser.openUri(YouTubeLinks.pageOf(id)) },
        modifier,
        thumbnail
    )
}

/** A video card whose play button opens the video in a tab of its own. */
@Composable
private fun VideoEmbed(
    path: RelativePath,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier,
    thumbnail: ImageBitmap?
) {
    val format = path.name.substringAfterLast('.').uppercase()

    NotekeaVideoCard(
        path.name.substringBeforeLast('.'),
        stringResource(Res.string.video_local_subtitle, format),
        stringResource(Res.string.video_play),
        { onIntent(EditorIntent.OnAttachmentOpen(path)) },
        modifier,
        thumbnail
    )
}

/**
 * An embedded note: its title (a click opens it) and its rendered text, with working links and its own embeds
 * ([nested]).
 */
@Composable
private fun EmbeddedNote(
    path: RelativePath,
    target: String,
    text: String,
    nested: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier
) {
    val section = MarkdownPatterns.anchorOfTarget(target)

    NotekeaEmbeddedNote(
        listOf(path.nameWithoutExtension, section)
            .filter { it.isNotBlank() }
            .joinToString(SECTION_SEPARATOR),
        stringResource(Res.string.embedded_note_open),
        { onIntent(EditorIntent.OnLinkClick(noteLinkOf(path))) },
        modifier
    ) { ReadingView(text, nested, onIntent) }
}

// What a click on a file's chip does: a tab of Notekea for the files it shows, the file's app for the others.
private fun hintOf(path: RelativePath): StringResource = if (FilesShownHere.holds(path)) {
    Res.string.attachment_tab_hint
} else {
    Res.string.attachment_open_hint
}

/** The link that opens the note at [path], as a click on a wiki link to it does. */
internal fun noteLinkOf(path: RelativePath): ReadLink.Note = ReadLink.Note(
    path.bare(),
    LinkKind.WIKI
)

@Preview
@Composable
private fun AttachmentBlockPreview() {
    val embed = Embed(
        0..0,
        PREVIEW_FILE,
        EmbedKind.WIKI,
        true
    )

    NotekeaPreviewThemes {
        Column {
            AttachmentBlock(
                AttachmentView(
                    embed,
                    AttachmentKind.OTHER,
                    RelativePath(PREVIEW_FILE)
                ),
                {}
            )

            AttachmentBlock(
                AttachmentView(embed, AttachmentKind.OTHER, null),
                {
                }
            )
        }
    }
}

private const val PREVIEW_FILE = "attachments/menu.pdf"
internal const val SECTION_SEPARATOR = " › "

// A file found in the vault: a chart drawn whole, a document's card with its first page, or a chip.
@Composable
private fun FileBlock(
    path: RelativePath,
    view: AttachmentView,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier
) {
    val chartPicture = LocalChartPicture.current
    val image = view.image
    val onOpen = { onIntent(EditorIntent.OnAttachmentOpen(path)) }
    val hint = stringResource(hintOf(path))

    when {
        chartPicture != null && view.kind == AttachmentKind.CHART -> {
            ChartEmbed(path, chartPicture, onOpen, modifier)
        }

        image != null -> {
            NotekeaDocumentCard(
                path.name,
                hint,
                image,
                onOpen,
                modifier
            )
        }

        else -> {
            NotekeaFileChip(path.name, hint, onOpen, modifier)
        }
    }
}
