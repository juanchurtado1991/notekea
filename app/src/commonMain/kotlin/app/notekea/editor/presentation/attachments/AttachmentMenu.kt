package app.notekea.editor.presentation.attachments

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.YouTubeLinks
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

/**
 * The ⋯ menu of an embedded file's [card]: open it, put another file in its place, a YouTube video's title, a
 * picture's width, and take it out of the note. What was read of the file ([view]) says which of them it has.
 */
@Composable
internal fun AttachmentMenu(
    card: NoteCard,
    view: AttachmentView?,
    onIntent: (EditorIntent) -> Unit
) {
    val browser = LocalUriHandler.current
    val onOpen = view?.let { openOf(view = it, browser = browser, onIntent = onIntent) }
    val isFile = view != null && view.kind !in listOf(AttachmentKind.NOTE, AttachmentKind.YOUTUBE)

    val open = NotekeaMenuItem(
        label = stringResource(resource = Res.string.card_menu_open),
        onClick = { onOpen?.invoke() },
        icon = NotekeaIcons.OpenFile
    ).takeIf { onOpen != null }

    val replace = NotekeaMenuItem(
        label = stringResource(resource = Res.string.card_menu_replace),
        onClick = {
            view?.let { onIntent(EditorIntent.OnAttachmentLocate(embed = it.embed)) }
        },
        icon = NotekeaIcons.ReplaceFile
    ).takeIf { isFile }

    val title = NotekeaMenuItem(
        label = stringResource(resource = Res.string.card_menu_title),
        onClick = { onIntent(EditorIntent.OnPieceEdit(range = card.range)) },
        icon = NotekeaIcons.Rename
    ).takeIf { view?.kind == AttachmentKind.YOUTUBE }

    val width = widthItem(card = card, width = view?.embed?.width, onIntent = onIntent)
        .takeIf { view?.kind == AttachmentKind.IMAGE }

    val remove = NotekeaMenuItem(
        label = stringResource(resource = Res.string.card_menu_remove),
        onClick = { onIntent(EditorIntent.OnCardRemove(range = card.range)) },
        icon = NotekeaIcons.Delete,
        supportingText = stringResource(resource = Res.string.card_menu_remove_hint)
    )

    NotekeaMenuButton(
        icon = NotekeaIcons.More,
        label = stringResource(resource = Res.string.card_menu),
        sections = listOf(listOfNotNull(open, replace, title, width), listOf(remove))
            .filter { it.isNotEmpty() },
        takesFocus = false
    )
}

/** What opens the file, the note or the video of [view]; null for one that is missing. */
private fun openOf(
    view: AttachmentView,
    browser: UriHandler,
    onIntent: (EditorIntent) -> Unit
): (() -> Unit)? {
    val path = view.path
    val videoId = view.youTubeId

    return when {
        videoId != null -> {
            { browser.openUri(uri = YouTubeLinks.pageOf(id = videoId)) }
        }

        path == null -> {
            null
        }

        view.kind == AttachmentKind.NOTE -> {
            { onIntent(EditorIntent.OnLinkClick(link = noteLinkOf(path = path))) }
        }

        else -> {
            { onIntent(EditorIntent.OnAttachmentOpen(path = path)) }
        }
    }
}

/** Width: the sizes beside the menu, with the one the note asks for marked. */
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
            label = stringResource(resource = label),
            onClick = { onIntent(EditorIntent.OnEmbedResize(range = card.range, width = size)) },
            isChecked = size == width
        )
    }

    return NotekeaMenuItem(
        label = stringResource(resource = Res.string.card_menu_width),
        onClick = {},
        icon = NotekeaIcons.Width,
        items = listOf(sizes)
    )
}

@Preview
@Composable
private fun AttachmentMenuPreview() {
    NotekeaPreviewThemes {
        AttachmentMenu(
            card = NoteCard(kind = CardKind.FILE, start = 0, end = 1),
            view = null,
            onIntent = {}
        )
    }
}
