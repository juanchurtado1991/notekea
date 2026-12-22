package app.notekea.editor.presentation.attachments

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.core.notes.domain.links.EmbedTarget
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.domain.CardKind
import app.notekea.editor.domain.NoteCard
import app.notekea.editor.presentation.model.EditorIntent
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

/** The ⋯ menu of an embedded file's [card]; what was read of the file ([view]) decides which items it has. */
@Composable
internal fun AttachmentMenu(
    card: NoteCard,
    view: AttachmentView?,
    onIntent: (EditorIntent) -> Unit
) {
    val browser = LocalUriHandler.current
    val onOpen = view?.let { openOf(it, browser, onIntent) }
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

/** What opens the file, the note or the video of [view]; null when it is missing. */
private fun openOf(
    view: AttachmentView,
    browser: UriHandler,
    onIntent: (EditorIntent) -> Unit
): (() -> Unit)? {
    val openNote = { path: RelativePath ->
        { onIntent(EditorIntent.OnLinkClick(noteLinkOf(path))) }
    }

    return when (view) {
        is AttachmentView.YouTube -> {
            { browser.openUri(YouTubeLinks.pageOf(view.id)) }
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

/** The width submenu, with the one the note asks for checked. */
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

@Preview
@Composable
private fun AttachmentMenuPreview() {
    NotekeaPreviewThemes {
        AttachmentMenu(
            NoteCard(CardKind.FILE, 0, 1),
            null,
            {}
        )
    }
}
