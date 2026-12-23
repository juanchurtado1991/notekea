package app.notekea.editor.presentation.attachments

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.KnownFiles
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
import app.notekea.core.presentation.platform.LocalLinkOpening
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.EmbedKind
import app.notekea.editor.domain.FilesShownHere
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.reading.ReadLink
import app.notekea.editor.presentation.reading.ReadingView
import app.notekea.editor.presentation.view.EmbedNoticeBlock
import app.notekea.resources.Res
import app.notekea.resources.attachment_folder_hint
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
    when (view) {
        is AttachmentView.Notice -> {
            EmbedNoticeBlock(view, onIntent, modifier)
        }

        is AttachmentView.Note -> {
            EmbeddedNote(view, onIntent, modifier)
        }

        is AttachmentView.YouTube -> {
            YouTubeEmbed(view, modifier)
        }

        is AttachmentView.File -> {
            FileBlock(view, onIntent, modifier)
        }

        is AttachmentView.Missing -> {
            NotekeaMissingFile(
                stringResource(Res.string.attachment_missing),
                view.embed.target,
                stringResource(Res.string.attachment_locate),
                { onIntent(EditorIntent.OnAttachmentLocate(view.embed)) }.takeIf { view.isLocatable },
                modifier
            )
        }
    }
}

/** A YouTube video card that opens the video in the browser; showing it never uses the network, only a click does. */
@Composable
private fun YouTubeEmbed(view: AttachmentView.YouTube, modifier: Modifier) {
    val openLink = LocalLinkOpening.current
    val shown = view.embed.label ?: stringResource(Res.string.video_youtube_untitled)

    NotekeaVideoCard(
        shown,
        stringResource(Res.string.video_youtube),
        stringResource(Res.string.video_play),
        { openLink(YouTubeLinks.pageOf(view.id)) },
        modifier,
        view.thumbnail
    )
}

/** A video card whose play button opens the video in a tab of its own. */
@Composable
private fun VideoEmbed(video: AttachmentView.File, onOpen: () -> Unit, modifier: Modifier) {
    val path = video.path
    val format = path.extension.uppercase()

    NotekeaVideoCard(
        path.name.substringBeforeLast('.'),
        stringResource(Res.string.video_local_subtitle, format),
        stringResource(Res.string.video_play),
        onOpen,
        modifier,
        video.image
    )
}

/** An embedded note: its title (a click opens it) and its rendered text, with working links and its own embeds. */
@Composable
private fun EmbeddedNote(
    note: AttachmentView.Note,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier
) {
    val section = MarkdownPatterns.anchorOfTarget(note.embed.target)

    NotekeaEmbeddedNote(
        listOf(note.path.nameWithoutExtension, section)
            .filter { it.isNotBlank() }
            .joinToString(SECTION_SEPARATOR),
        stringResource(Res.string.embedded_note_open),
        { onIntent(EditorIntent.OnLinkClick(noteLinkOf(note.path))) },
        modifier
    ) { ReadingView(note.text, note.nested, onIntent) }
}

// What a click on a file's chip does: a tab of Notekea for the files it shows, the file's app for the others it knows.
private fun hintOf(path: RelativePath): StringResource = when {
    FilesShownHere.holds(path) -> Res.string.attachment_tab_hint
    KnownFiles.holds(path) -> Res.string.attachment_open_hint
    else -> Res.string.attachment_folder_hint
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
                AttachmentView.File(
                    embed,
                    RelativePath(PREVIEW_FILE)
                ),
                {}
            )

            AttachmentBlock(
                AttachmentView.Missing(embed),
                {}
            )
        }
    }
}

private const val PREVIEW_FILE = "attachments/menu.pdf"
internal const val SECTION_SEPARATOR = " › "

// A file found in the vault: a video's card, a picture, a chart drawn whole, a document's card with its first page, or
// a chip.
@Composable
private fun FileBlock(
    file: AttachmentView.File,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier
) {
    val chartPicture = LocalChartPicture.current
    val path = file.path
    val image = file.image
    val onOpen = { onIntent(EditorIntent.OnAttachmentOpen(path)) }
    val hint = stringResource(hintOf(path))

    when {
        file.kind == AttachmentKind.VIDEO -> {
            VideoEmbed(file, onOpen, modifier)
        }

        chartPicture != null && file.kind == AttachmentKind.CHART -> {
            ChartEmbed(path, chartPicture, onOpen, modifier)
        }

        image == null -> {
            NotekeaFileChip(path.name, hint, onOpen, modifier)
        }

        file.kind == AttachmentKind.IMAGE -> {
            NotekeaAttachmentImage(
                image,
                file.embed.label ?: file.embed.target,
                modifier,
                file.embed.width?.dp
            )
        }

        else -> {
            NotekeaDocumentCard(
                path.name,
                hint,
                image,
                onOpen,
                modifier
            )
        }
    }
}
