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
        menu = {
            menuSections(
                row = row,
                state = state(),
                createItems = createItems(),
                onIntent = onIntent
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
        TreeRow.Folder(path = path, depth = 0, fileCount = 0, isExpanded = false)
    }

    FolderCard.Kind.NOTE -> {
        TreeRow.Note(path = path, depth = 0, modifiedAt = null)
    }

    FolderCard.Kind.IMAGE, FolderCard.Kind.FILE -> {
        TreeRow.File(path = path, depth = 0, modifiedAt = null)
    }
}

@Composable
private fun menuSections(
    row: TreeRow,
    state: VaultTreeState,
    createItems: List<NotekeaMenuItem>,
    onIntent: (VaultTreeIntent) -> Unit
): List<List<NotekeaMenuItem>> {
    val actedOn = state.actedOn(path = row.path)

    if (actedOn.size > 1) {
        return listOf(
            listOf(
                deleteAllItem(count = actedOn.size, state = state, onIntent = onIntent)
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
        webSection(row = row),
        cardsSection(row = row) + listOfNotNull(graphItem(row = row)),
        editSection(row = row, state = state, onIntent = onIntent),
        listOf(
            NotekeaMenuItem(
                label = stringResource(resource = deleteResource),
                onClick = {
                    onIntent(VaultTreeIntent.OnDeleteRequest(path = row.path, isWithChosen = true))
                },
                icon = NotekeaIcons.Delete,
                shortcutHint = state
                    .platformConventions
                    .deleteShortcut
                    .label(operatingSystem = state.platformConventions.operatingSystem),
                isDestructive = true
            )
        )
    ).filter { it.isNotEmpty() }
}

// The entries chosen together go to the trash, asked first (the developer's request of 2026-12-14).
@Composable
private fun deleteAllItem(
    count: Int,
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit
): NotekeaMenuItem {
    val conventions = state.platformConventions

    val shortcutHint =
        conventions.deleteShortcut.label(operatingSystem = conventions.operatingSystem)

    return NotekeaMenuItem(
        label = pluralStringResource(Res.plurals.tree_delete_many, count, count),
        onClick = {
            onIntent(
                VaultTreeIntent.OnDeleteRequest(path = state.selectedPath, isWithChosen = true)
            )
        },
        icon = NotekeaIcons.Delete,
        shortcutHint = shortcutHint,
        isDestructive = true
    )
}

// Update from the web, for the Web sources folder and what it holds (the developer's request of 2026-11-13).
@Composable
private fun webSection(row: TreeRow): List<NotekeaMenuItem> {
    val update = LocalWebSourceUpdater.current ?: return emptyList()
    val isWebSource = WebSourcesFolder.holds(path = row.path) && row !is TreeRow.File
    if (!isWebSource) return emptyList()

    return listOf(
        NotekeaMenuItem(
            label = stringResource(resource = Res.string.tree_update_web),
            onClick = { update(row.path) },
            icon = NotekeaIcons.Refresh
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
            label = stringResource(resource = Res.string.tree_make_cards),
            onClick = { ask(request) },
            icon = NotekeaIcons.Study
        )
    )
}

// A note's own graph, opened around it (the developer's request of 2026-12-14).
@Composable
private fun graphItem(row: TreeRow): NotekeaMenuItem? {
    val open = LocalGraphOpener.current ?: return null
    val label = stringResource(resource = Res.string.graph_open_note)
    if (row !is TreeRow.Note) return null

    return NotekeaMenuItem(
        label = label,
        onClick = { open(row.path) },
        icon = NotekeaIcons.Graph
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

    val bookmarkLabel =
        if (row.path in state.bookmarks) strings.tree_bookmark_remove else strings.tree_bookmark_add

    return listOfNotNull(
        NotekeaMenuItem(
            label = stringResource(resource = bookmarkLabel),
            onClick = { onIntent(BookmarkIntent.OnToggle(path = row.path)) },
            icon = NotekeaIcons.Bookmark,
            shortcutHint = state.platformConventions.bookmarkShortcut.label(operatingSystem = os)
        ),
        NotekeaMenuItem(
            label = stringResource(resource = Res.string.tree_rename),
            onClick = { onIntent(VaultTreeIntent.OnRenameRequest(path = row.path)) },
            icon = NotekeaIcons.Rename,
            shortcutHint = state.platformConventions.renameShortcut.label(operatingSystem = os)
        ),
        duplicateItem(row = row, onIntent = onIntent),
        NotekeaMenuItem(
            label = stringResource(resource = revealLabel(operatingSystem = os)),
            onClick = { onIntent(VaultTreeIntent.OnRevealRequest(path = row.path)) },
            icon = NotekeaIcons.Reveal
        )
    )
}

// A copy of a note beside it (the developer's request of 2026-11-14); a folder or another file has none.
@Composable
private fun duplicateItem(row: TreeRow, onIntent: (VaultTreeIntent) -> Unit): NotekeaMenuItem? {
    val suffix = stringResource(resource = Res.string.tree_copy_suffix)
    val label = stringResource(resource = Res.string.tree_duplicate)
    if (row !is TreeRow.Note) return null

    return NotekeaMenuItem(
        label = label,
        onClick = {
            onIntent(
                VaultTreeIntent.OnDuplicate(path = row.path, suffix = suffix)
            )
        },
        icon = NotekeaIcons.Duplicate
    )
}

@Preview
@Composable
private fun EntryMenuAreaPreview() {
    val state = TreePreviewData.state()

    NotekeaPreviewThemes {
        EntryMenuArea(
            row = state.rows.first(),
            state = { state },
            onIntent = {}
        ) { Text(text = TreePreviewData.VAULT_NAME) }
    }
}
