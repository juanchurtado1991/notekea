package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.shell.domain.ChatVaultChange
import app.notekea.shell.domain.ChatVaultChanges
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.VaultTreeEffect
import kotlinx.coroutines.flow.filter
import org.koin.compose.koinInject

/** The chat's moves, trashes and bookmarks in the vault at [vaultPath], followed as the tree's own are. */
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

/** One chat change, told to the tabs, the editors and the graph as the tree's effect would be. */
internal fun followChatVaultChange(change: ChatVaultChange, viewModels: WorkspaceViewModels) {
    when (change) {
        is ChatVaultChange.Moved -> {
            followTreeEffect(
                VaultTreeEffect.EntryRenamed(change.from, change.to),
                viewModels
            )

            if (change.rewritten.isNotEmpty()) {
                followTreeEffect(
                    VaultTreeEffect.LinksRewritten(
                        change.rewritten,
                        change.originals
                    ),
                    viewModels
                )
            }
        }

        is ChatVaultChange.Trashed -> {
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
