package app.notekea.feature.editor.presentation.attachments

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.designsystem.components.attachments.NotekeaAttachmentImage
import app.notekea.core.designsystem.components.attachments.NotekeaDocumentCard
import app.notekea.core.designsystem.components.attachments.NotekeaEmbeddedNote
import app.notekea.core.designsystem.components.attachments.NotekeaFileChip
import app.notekea.core.designsystem.components.attachments.NotekeaMissingFile
import app.notekea.core.designsystem.components.attachments.NotekeaVideoCard
import app.notekea.core.designsystem.platform.LocalLinkOpening
import app.notekea.core.notes.domain.attachments.AttachmentKind
import app.notekea.core.notes.domain.attachments.YouTubeLinks
import app.notekea.core.notes.domain.files.KnownFiles
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.ui.environment.LocalChartPicture
import app.notekea.feature.editor.domain.attachments.FilesShownHere
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.reading.ReadLink
import app.notekea.feature.editor.presentation.reading.ReadingView
import app.notekea.feature.editor.presentation.view.EmbedNoticeBlock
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

/** Showing it never uses the network, only a click does. */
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

private fun hintOf(path: RelativePath): StringResource = when {
    FilesShownHere.holds(path) -> Res.string.attachment_tab_hint
    KnownFiles.holds(path) -> Res.string.attachment_open_hint
    else -> Res.string.attachment_folder_hint
}

internal fun noteLinkOf(path: RelativePath): ReadLink.Note = ReadLink.Note(path.bare(), LinkKind.WIKI)

internal const val SECTION_SEPARATOR = " › "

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
