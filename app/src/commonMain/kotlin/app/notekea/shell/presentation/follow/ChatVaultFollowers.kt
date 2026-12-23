package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.shell.domain.ChatVaultChange
import app.notekea.shell.domain.ChatVaultChanges
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.flow.filter
import org.koin.compose.koinInject

/** The chat's moves, rewrites, trashes and bookmarks in the vault at [vaultPath], followed as the tree's own are. */
@Composable
internal fun FollowChatVaultChanges(vaultPath: String, viewModels: WorkspaceViewModels) {
    val changes = koinInject<ChatVaultChanges>()

    LaunchedEffect(changes, vaultPath, viewModels) {
        changes
            .changes
            .filter { it.vaultPath == vaultPath }
            .collect { followChatVaultChange(it, viewModels) }
    }
}

/** One chat change, told to the tabs, the editors and the graph as the tree's effect would be, and to the tree. */
internal fun followChatVaultChange(change: ChatVaultChange, viewModels: WorkspaceViewModels) {
    when (change) {
        is ChatVaultChange.Moved -> {
            viewModels.tree.onIntent(VaultTreeIntent.OnMovedByChat(change.from, change.to))

            followTreeEffect(
                VaultTreeEffect.EntryRenamed(change.from, change.to),
                viewModels
            )

            followTreeEffect(
                VaultTreeEffect.NotesRewritten(change.rewritten),
                viewModels
            )
        }

        is ChatVaultChange.Rewritten -> {
            viewModels.noteRewritten(change.path)
        }

        is ChatVaultChange.Trashed -> {
            viewModels.tree.onIntent(VaultTreeIntent.OnTrashedByChat(change.path))

            followTreeEffect(
                VaultTreeEffect.EntryDeleted(change.path),
                viewModels
            )
        }

        is ChatVaultChange.BookmarksChanged -> {
            viewModels.tree.onIntent(BookmarkIntent.OnStoreChange)
        }
    }
}
