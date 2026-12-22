package app.notekea.tree.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.presentation.notesErrorMessage
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaSectionHeader
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.feedback.ErrorBanner
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSkeletonRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.error_unexpected
import app.notekea.resources.tree_empty_message
import app.notekea.resources.tree_empty_title
import app.notekea.resources.tree_files
import app.notekea.resources.tree_links_more
import app.notekea.resources.tree_links_skipped
import app.notekea.resources.tree_links_updated
import app.notekea.resources.tree_loading
import app.notekea.resources.tree_moved_to_vault_trash
import app.notekea.resources.tree_new_folder
import app.notekea.resources.tree_new_note
import app.notekea.resources.tree_notice_dismiss
import app.notekea.resources.tree_retry
import app.notekea.resources.tree_unsaved_in_memory
import app.notekea.resources.tree_unsaved_kept
import app.notekea.resources.tree_untitled_folder
import app.notekea.resources.tree_untitled_note
import app.notekea.tree.presentation.model.TreeNotice
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import app.notekea.tree.presentation.view.BookmarksSection
import app.notekea.tree.presentation.view.SidebarHeader
import app.notekea.tree.presentation.view.SidebarHeaderActions
import app.notekea.tree.presentation.view.TreeList
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val NAMED_NOTES = 3
private const val NAME_SEPARATOR = ", "
private const val NOTICE_SEPARATOR = " "
private const val NOTICE_VISIBLE_MILLIS = 10_000L
private const val PREVIEW_HEIGHT_DP = 520
private val SKELETON_ROWS = listOf(
    0 to 0.55f,
    0 to 0.4f,
    1 to 0.6f,
    1 to 0.5f,
    0 to 0.45f,
    0 to 0.65f,
    1 to 0.5f
)

/**
 * The vault sidebar: header with the vault's name and the tree actions, then the tree in one of its states (skeleton
 * while the first scan runs, the error with Retry, the empty vault with a New note action, or the notes); another vault
 * opens from the tool rail. Action errors and notices sit above the tree until dismissed.
 */
@Composable
internal fun VaultSidebar(
    state: VaultTreeState,
    vaultName: String,
    onIntent: (VaultTreeIntent) -> Unit
) {
    val untitledNote = stringResource(Res.string.tree_untitled_note)

    Surface(
        Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            SidebarHeader(
                vaultName,
                state.vaultPath,
                state.sort,
                state.platformConventions,
                SidebarHeaderActions(
                    { onIntent(VaultTreeIntent.OnSortChange(it)) },
                    { onIntent(VaultTreeIntent.OnExpandAll) },
                    { onIntent(VaultTreeIntent.OnCollapseAll) },
                    { onIntent(VaultTreeIntent.OnSidebarToggle) }
                )
            )

            SidebarMessages(state, onIntent)

            BookmarksSection(
                state,
                onIntent,
                Modifier.padding(top = NotekeaDimensions.SpacingS)
            )

            // "Files" only tells the tree from the bookmarks above it: alone, the tree needs no name.
            if (state.bookmarks.paths.isNotEmpty()) {
                NotekeaSectionHeader(
                    stringResource(Res.string.tree_files),
                    Modifier.padding(
                        top = NotekeaDimensions.SpacingS,
                        start = NotekeaDimensions.SpacingXs
                    )
                )
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                SidebarBody(state, onIntent, untitledNote)
            }
        }
    }
}

/** A note or a folder made in a vault with nothing in it, where no row is there to right-click. */
@Composable
private fun EmptyVaultActions(onIntent: (VaultTreeIntent) -> Unit, untitledNote: String) {
    val untitledFolder = stringResource(Res.string.tree_untitled_folder)

    Row(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        NotekeaButton(
            stringResource(Res.string.tree_new_note),
            { onIntent(VaultTreeIntent.OnNewNoteClick(untitledNote)) }
        )

        NotekeaButton(
            stringResource(Res.string.tree_new_folder),
            { onIntent(VaultTreeIntent.OnNewFolderClick(untitledFolder)) },
            style = NotekeaButtonStyle.SECONDARY
        )
    }
}

@Composable
private fun SidebarBody(
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit,
    untitledNote: String
) {
    val loadError = state.loadError

    when {
        state.isLoading -> {
            SkeletonTree()
        }

        loadError != null -> {
            ErrorBanner(
                notesErrorMessage(
                    loadError,
                    state.platformConventions
                ),
                Modifier.padding(NotekeaDimensions.SpacingS),
                action = {
                    NotekeaButton(
                        stringResource(Res.string.tree_retry),
                        { onIntent(VaultTreeIntent.OnRetryClick) },
                        style = NotekeaButtonStyle.SECONDARY
                    )
                }
            )
        }

        state.rows.isEmpty() -> {
            EmptyState(
                stringResource(Res.string.tree_empty_title),
                stringResource(Res.string.tree_empty_message),
                action = { EmptyVaultActions(onIntent, untitledNote) }
            )
        }

        else -> {
            TreeList(state, onIntent)
        }
    }
}

@Composable
private fun SidebarMessages(state: VaultTreeState, onIntent: (VaultTreeIntent) -> Unit) {
    val actionError = state.actionError

    val messageModifier = Modifier.padding(
        NotekeaDimensions.SpacingS,
        end = NotekeaDimensions.SpacingS,
        top = NotekeaDimensions.SpacingS
    )

    if (actionError != null || state.hasUnexpectedError) {
        val actionMessage = actionError?.let {
            notesErrorMessage(it, state.platformConventions)
        }

        ErrorBanner(
            actionMessage ?: stringResource(Res.string.error_unexpected),
            messageModifier,
            { onIntent(VaultTreeIntent.OnErrorDismiss) }
        )
    }

    state.notice?.let { notice ->
        // A notice reports something that went well: it leaves by itself, and OK closes it sooner.
        LaunchedEffect(notice) {
            delay(NOTICE_VISIBLE_MILLIS)
            onIntent(VaultTreeIntent.OnNoticeDismiss)
        }

        Row(messageModifier, verticalAlignment = Alignment.CenterVertically) {
            Text(
                noticeText(notice),
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            NotekeaButton(
                stringResource(Res.string.tree_notice_dismiss),
                { onIntent(VaultTreeIntent.OnNoticeDismiss) },
                style = NotekeaButtonStyle.TEXT
            )
        }
    }
}

/** Up to three note names (`Welcome, 2026-10-20, Read mode`), then how many more. */
@Composable
private fun namedNotes(notes: List<String>): String {
    val shown = notes.take(n = NAMED_NOTES).joinToString(NAME_SEPARATOR)
    val more = notes.size - NAMED_NOTES

    return if (more > 0) {
        pluralStringResource(Res.plurals.tree_links_more, more, shown, more)
    } else {
        shown
    }
}

@Composable
private fun noticeText(notice: TreeNotice): String = when (notice) {
    is TreeNotice.LinksUpdated -> {
        listOfNotNull(
            pluralStringResource(
                Res.plurals.tree_links_updated,
                notice.notes.size,
                notice.notes.size,
                namedNotes(notice.notes)
            ),
            notice
                .skippedCount
                .takeIf { it > 0 }
                ?.let { pluralStringResource(Res.plurals.tree_links_skipped, it, it) }
        ).joinToString(NOTICE_SEPARATOR)
    }

    is TreeNotice.MovedToVaultTrash -> {
        stringResource(
            Res.string.tree_moved_to_vault_trash,
            notice.name
        )
    }

    is TreeNotice.UnsavedKept -> {
        notice.copy?.let { stringResource(Res.string.tree_unsaved_kept, notice.note, it) }
            ?: stringResource(Res.string.tree_unsaved_in_memory, notice.note)
    }
}

@Composable
private fun SkeletonTree() {
    val loading = stringResource(Res.string.tree_loading)

    Column(Modifier.semantics { contentDescription = loading }) {
        SKELETON_ROWS.forEach { (depth, fraction) ->
            NotekeaSkeletonRow(fraction, depth = depth)
        }
    }
}

@Composable
private fun SidebarPreviewFrame(state: VaultTreeState) {
    NotekeaPreviewThemes {
        Box(
            Modifier
                .width(
                    width = state.sidebarWidthDp.dp
                ).height(PREVIEW_HEIGHT_DP.dp)
        ) { VaultSidebar(state, TreePreviewData.VAULT_NAME, {}) }
    }
}

@Preview
@Composable
private fun VaultSidebarPreview() {
    SidebarPreviewFrame(TreePreviewData.state())
}

@Preview
@Composable
private fun VaultSidebarLoadingPreview() {
    SidebarPreviewFrame(TreePreviewData.state().copy(isLoading = true))
}

@Preview
@Composable
private fun VaultSidebarEmptyPreview() {
    SidebarPreviewFrame(TreePreviewData.state().copy(rows = emptyList()))
}

@Preview
@Composable
private fun VaultSidebarErrorPreview() {
    SidebarPreviewFrame(
        TreePreviewData.state().copy(
            rows = emptyList(),
            loadError = NotesError.PermissionDenied(TreePreviewData.VAULT_PATH)
        )
    )
}

@Preview
@Composable
private fun VaultSidebarMessagesPreview() {
    SidebarPreviewFrame(
        TreePreviewData.state().copy(
            actionError = NotesError.NameTaken("Arepas.md"),
            notice = TreeNotice.MovedToVaultTrash("Reading list")
        )
    )
}
