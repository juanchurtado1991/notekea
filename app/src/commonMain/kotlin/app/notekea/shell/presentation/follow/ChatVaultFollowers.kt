package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import app.notekea.shell.domain.ChatVaultChange
import app.notekea.shell.domain.ChatVaultChanges
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.VaultTreeEffect
import kotlinx.coroutines.flow.filter
import org.koin.compose.koinInject

/**
 * The chat's moves, trashes and bookmarks in the vault at [vaultPath], followed as the tree's own are: only its
 * `opened` note reached the window, so an open editor took a moved note for deleted and its Restore made it twice
 * (code review 2026-12-11).
 */
@Composable
internal fun FollowChatVaultChanges(vaultPath: String, viewModels: WorkspaceViewModels) {
    val changes = koinInject<ChatVaultChanges>()

    // The window's view models are built again on each change of the tabs: the latest ones follow.
    val current by rememberUpdatedState(newValue = viewModels)

    LaunchedEffect(changes, vaultPath) {
        changes
            .changes
            .filter { it.vaultPath == vaultPath }
            .collect { followChatVaultChange(change = it, viewModels = current) }
    }
}

/** One change of the chat's, told to the tabs, the editors and the graph as the tree's effect would be. */
internal fun followChatVaultChange(change: ChatVaultChange, viewModels: WorkspaceViewModels) {
    when (change) {
        is ChatVaultChange.Moved -> {
            followTreeEffect(
                effect = VaultTreeEffect.EntryRenamed(from = change.from, to = change.to),
                viewModels = viewModels
            )

            if (change.rewritten.isNotEmpty()) {
                followTreeEffect(
                    effect = VaultTreeEffect.LinksRewritten(
                        notes = change.rewritten,
                        originals = change.originals
                    ),
                    viewModels = viewModels
                )
            }
        }

        is ChatVaultChange.Trashed -> {
            followTreeEffect(
                effect = VaultTreeEffect.EntryDeleted(path = change.path),
                viewModels = viewModels
            )
        }

        is ChatVaultChange.BookmarksChanged -> {
            viewModels.tree.onIntent(intent = BookmarkIntent.OnStoreChange)
        }
    }
}
