package app.notekea.tree.presentation.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuState
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.LocalChatAsker
import app.notekea.core.presentation.platform.LocalGraphOpener
import app.notekea.core.presentation.platform.LocalWebSourceUpdater
import app.notekea.core.presentation.platform.label
import app.notekea.resources.Res
import app.notekea.resources.graph_open_note
import app.notekea.resources.tree_bookmark_add
import app.notekea.resources.tree_bookmark_remove
import app.notekea.resources.tree_cards_of_folder
import app.notekea.resources.tree_cards_of_note
import app.notekea.resources.tree_copy_suffix
import app.notekea.resources.tree_delete_file
import app.notekea.resources.tree_delete_folder
import app.notekea.resources.tree_delete_many
import app.notekea.resources.tree_delete_note
import app.notekea.resources.tree_duplicate
import app.notekea.resources.tree_make_cards
import app.notekea.resources.tree_rename
import app.notekea.resources.tree_update_web
import app.notekea.tree.domain.FolderCard
import app.notekea.tree.domain.TreeRow
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * [content] with the menu of a vault entry, in the tree or a folder's grid: [createItems] when there are any, then
 * bookmark, rename and show in the file manager, then delete; for one of several entries chosen, only what applies to
 * them all, delete. It is built, from the latest [state], only while open.
 */
@Composable
internal fun EntryMenuArea(
    row: TreeRow,
    state: () -> VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit,
    createItems: @Composable () -> List<NotekeaMenuItem> = { emptyList() },
    menuState: NotekeaContextMenuState = remember { NotekeaContextMenuState() },
    onOpenByPointer: () -> Unit = {},
    content: @Composable () -> Unit
) {
    NotekeaContextMenuArea(
        {
            menuSections(
                row,
                state(),
                createItems(),
                onIntent
            )
        },
        state = menuState,
        onOpenByPointer = onOpenByPointer,
        content = content
    )
}

/** The row a folder's card stands for, in what its menu says and does. */
internal fun FolderCard.asTreeRow(): TreeRow = when (kind) {
    FolderCard.Kind.FOLDER -> {
        TreeRow.Folder(path, 0, 0, false)
    }

    FolderCard.Kind.NOTE -> {
        TreeRow.Note(path, 0, null)
    }

    FolderCard.Kind.IMAGE, FolderCard.Kind.FILE -> {
        TreeRow.File(path, 0, null)
    }
}

@Composable
private fun menuSections(
    row: TreeRow,
    state: VaultTreeState,
    createItems: List<NotekeaMenuItem>,
    onIntent: (VaultTreeIntent) -> Unit
): List<List<NotekeaMenuItem>> {
    val actedOn = state.actedOn(row.path)

    if (actedOn.size > 1) {
        return listOf(
            listOf(
                deleteAllItem(actedOn.size, state, onIntent)
            )
        )
    }

    val deleteResource = when (row) {
        is TreeRow.Folder -> Res.string.tree_delete_folder
        is TreeRow.Note -> Res.string.tree_delete_note
        is TreeRow.File -> Res.string.tree_delete_file
    }

    return listOf(
        createItems,
        webSection(row),
        cardsSection(row = row) + listOfNotNull(graphItem(row)),
        editSection(row, state, onIntent),
        listOf(
            NotekeaMenuItem(
                stringResource(deleteResource),
                {
                    onIntent(VaultTreeIntent.OnDeleteRequest(row.path, true))
                },
                NotekeaIcons.Delete,
                state
                    .platformConventions
                    .deleteShortcut
                    .label(state.platformConventions.operatingSystem),
                true
            )
        )
    ).filter { it.isNotEmpty() }
}

// The entries chosen together go to the trash, asked first.
@Composable
private fun deleteAllItem(
    count: Int,
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit
): NotekeaMenuItem {
    val conventions = state.platformConventions

    val shortcutHint = conventions.deleteShortcut.label(conventions.operatingSystem)

    return NotekeaMenuItem(
        pluralStringResource(Res.plurals.tree_delete_many, count, count),
        {
            onIntent(
                VaultTreeIntent.OnDeleteRequest(state.selectedPath, true)
            )
        },
        NotekeaIcons.Delete,
        shortcutHint,
        true
    )
}

// Update from the web, for the Web sources folder and what it holds.
@Composable
private fun webSection(row: TreeRow): List<NotekeaMenuItem> {
    val update = LocalWebSourceUpdater.current ?: return emptyList()
    val isWebSource = WebSourcesFolder.holds(row.path) && row !is TreeRow.File
    if (!isWebSource) return emptyList()

    return listOf(
        NotekeaMenuItem(
            stringResource(Res.string.tree_update_web),
            { update(row.path) },
            NotekeaIcons.Refresh
        )
    )
}

// Study cards of a note or of every note in a folder, made by the chat, which shows what it makes before writing it.
@Composable
private fun cardsSection(row: TreeRow): List<NotekeaMenuItem> {
    val ask = LocalChatAsker.current ?: return emptyList()

    val request = when (row) {
        is TreeRow.Folder -> stringResource(Res.string.tree_cards_of_folder, row.path.value)
        is TreeRow.Note -> stringResource(Res.string.tree_cards_of_note, row.path.bare())
        is TreeRow.File -> return emptyList()
    }

    return listOf(
        NotekeaMenuItem(
            stringResource(Res.string.tree_make_cards),
            { ask(request) },
            NotekeaIcons.Study
        )
    )
}

// A note's own graph, opened around it.
@Composable
private fun graphItem(row: TreeRow): NotekeaMenuItem? {
    val open = LocalGraphOpener.current ?: return null
    val label = stringResource(Res.string.graph_open_note)
    if (row !is TreeRow.Note) return null

    return NotekeaMenuItem(
        label,
        { open(row.path) },
        NotekeaIcons.Graph
    )
}

@Composable
private fun editSection(
    row: TreeRow,
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit
): List<NotekeaMenuItem> {
    val os = state.platformConventions.operatingSystem
    val strings = Res.string

    val bookmarkLabel = if (row.path in state.bookmarks) strings.tree_bookmark_remove else strings.tree_bookmark_add

    return listOfNotNull(
        NotekeaMenuItem(
            stringResource(bookmarkLabel),
            { onIntent(BookmarkIntent.OnToggle(row.path)) },
            NotekeaIcons.Bookmark,
            state.platformConventions.bookmarkShortcut.label(os)
        ),
        NotekeaMenuItem(
            stringResource(Res.string.tree_rename),
            { onIntent(VaultTreeIntent.OnRenameRequest(row.path)) },
            NotekeaIcons.Rename,
            state.platformConventions.renameShortcut.label(os)
        ),
        duplicateItem(row, onIntent),
        NotekeaMenuItem(
            stringResource(revealLabel(os)),
            { onIntent(VaultTreeIntent.OnRevealRequest(row.path)) },
            NotekeaIcons.Reveal
        )
    )
}

// A copy of a note beside it; a folder or another file has none.
@Composable
private fun duplicateItem(row: TreeRow, onIntent: (VaultTreeIntent) -> Unit): NotekeaMenuItem? {
    val suffix = stringResource(Res.string.tree_copy_suffix)
    val label = stringResource(Res.string.tree_duplicate)
    if (row !is TreeRow.Note) return null

    return NotekeaMenuItem(
        label,
        {
            onIntent(
                VaultTreeIntent.OnDuplicate(row.path, suffix)
            )
        },
        NotekeaIcons.Duplicate
    )
}

@Preview
@Composable
private fun EntryMenuAreaPreview() {
    val state = TreePreviewData.state()

    NotekeaPreviewThemes {
        EntryMenuArea(
            state.rows.first(),
            { state },
            {}
        ) { Text(TreePreviewData.VAULT_NAME) }
    }
}
