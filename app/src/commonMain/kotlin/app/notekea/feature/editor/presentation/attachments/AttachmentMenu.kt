package app.notekea.feature.editor.presentation.attachments

import androidx.compose.runtime.Composable
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.designsystem.platform.LocalLinkOpening
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.notes.domain.attachments.AttachmentKind
import app.notekea.core.notes.domain.attachments.YouTubeLinks
import app.notekea.core.notes.domain.links.EmbedTarget
import app.notekea.feature.editor.domain.blocks.NoteCard
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.resources.Res
import app.notekea.resources.card_menu
import app.notekea.resources.card_menu_open
import app.notekea.resources.card_menu_remove
import app.notekea.resources.card_menu_remove_hint
import app.notekea.resources.card_menu_replace
import app.notekea.resources.card_menu_title
import app.notekea.resources.card_menu_width
import app.notekea.resources.card_menu_width_large
import app.notekea.resources.card_menu_width_medium
import app.notekea.resources.card_menu_width_original
import app.notekea.resources.card_menu_width_small
import org.jetbrains.compose.resources.stringResource

private const val WIDTH_LARGE_DP = 600
private const val WIDTH_MEDIUM_DP = 400
private const val WIDTH_SMALL_DP = 200

@Composable
internal fun AttachmentMenu(
    card: NoteCard,
    view: AttachmentView?,
    onIntent: (EditorIntent) -> Unit
) {
    val openLink = LocalLinkOpening.current
    val onOpen = view?.let { openOf(it, openLink, onIntent) }
    val file = view?.takeIf { it is AttachmentView.File || it is AttachmentView.Missing }?.embed
    val isPicture = file != null && AttachmentKind.of(EmbedTarget.nameOf(file.target)) == AttachmentKind.IMAGE

    val open = NotekeaMenuItem(
        label = stringResource(Res.string.card_menu_open),
        onClick = { onOpen?.invoke() },
        icon = NotekeaIcons.OpenFile
    ).takeIf { onOpen != null }

    val replace = NotekeaMenuItem(
        label = stringResource(Res.string.card_menu_replace),
        onClick = {
            file?.let { onIntent(EditorIntent.OnAttachmentLocate(it)) }
        },
        icon = NotekeaIcons.ReplaceFile
    ).takeIf { file != null }

    val title = NotekeaMenuItem(
        label = stringResource(Res.string.card_menu_title),
        onClick = { onIntent(EditorIntent.OnPieceEdit(card.range)) },
        icon = NotekeaIcons.Rename
    ).takeIf { view is AttachmentView.YouTube }

    val width = widthItem(card = card, width = file?.width, onIntent = onIntent)
        .takeIf { isPicture }

    val remove = NotekeaMenuItem(
        stringResource(Res.string.card_menu_remove),
        { onIntent(EditorIntent.OnCardRemove(card.range)) },
        NotekeaIcons.Delete,
        supportingText = stringResource(Res.string.card_menu_remove_hint)
    )

    NotekeaMenuButton(
        NotekeaIcons.More,
        stringResource(Res.string.card_menu),
        listOf(listOfNotNull(open, replace, title, width), listOf(remove))
            .filter { it.isNotEmpty() },
        takesFocus = false
    )
}

private fun openOf(
    view: AttachmentView,
    openLink: (String) -> Unit,
    onIntent: (EditorIntent) -> Unit
): (() -> Unit)? {
    val openNote = { path: RelativePath ->
        { onIntent(EditorIntent.OnLinkClick(noteLinkOf(path))) }
    }

    return when (view) {
        is AttachmentView.YouTube -> {
            { openLink(YouTubeLinks.pageOf(view.id)) }
        }

        is AttachmentView.File -> {
            { onIntent(EditorIntent.OnAttachmentOpen(view.path)) }
        }

        is AttachmentView.Note -> {
            openNote(view.path)
        }

        is AttachmentView.Notice -> {
            view.path?.let(openNote)
        }

        is AttachmentView.Missing -> {
            null
        }
    }
}

@Composable
private fun widthItem(
    card: NoteCard,
    width: Int?,
    onIntent: (EditorIntent) -> Unit
): NotekeaMenuItem {
    val sizes = listOf(
        WIDTH_SMALL_DP to Res.string.card_menu_width_small,
        WIDTH_MEDIUM_DP to Res.string.card_menu_width_medium,
        WIDTH_LARGE_DP to Res.string.card_menu_width_large,
        null to Res.string.card_menu_width_original
    ).map { (size, label) ->
        NotekeaMenuItem(
            stringResource(label),
            { onIntent(EditorIntent.OnEmbedResize(card.range, size)) },
            isChecked = size == width
        )
    }

    return NotekeaMenuItem(
        stringResource(Res.string.card_menu_width),
        {},
        NotekeaIcons.Width,
        items = listOf(sizes)
    )
}
