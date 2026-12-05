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
    val untitledNote = stringResource(resource = Res.string.tree_untitled_note)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            SidebarHeader(
                vaultName = vaultName,
                vaultPath = state.vaultPath,
                sort = state.sort,
                platformConventions = state.platformConventions,
                actions = SidebarHeaderActions(
                    onSortChange = { onIntent(VaultTreeIntent.OnSortChange(sort = it)) },
                    onExpandAll = { onIntent(VaultTreeIntent.OnExpandAll) },
                    onCollapseAll = { onIntent(VaultTreeIntent.OnCollapseAll) },
                    onMinimize = { onIntent(VaultTreeIntent.OnSidebarToggle) }
                )
            )

            SidebarMessages(state = state, onIntent = onIntent)

            BookmarksSection(
                state = state,
                onIntent = onIntent,
                modifier = Modifier.padding(top = NotekeaDimensions.SpacingS)
            )

            // "Files" only tells the tree from the bookmarks above it: alone, the tree needs no name.
            if (state.bookmarks.paths.isNotEmpty()) {
                NotekeaSectionHeader(
                    title = stringResource(resource = Res.string.tree_files),
                    modifier = Modifier.padding(
                        top = NotekeaDimensions.SpacingS,
                        start = NotekeaDimensions.SpacingXs
                    )
                )
            }

            Box(modifier = Modifier.weight(weight = 1f).fillMaxWidth()) {
                SidebarBody(state = state, onIntent = onIntent, untitledNote = untitledNote)
            }
        }
    }
}

/** A note or a folder made in a vault with nothing in it, where no row is there to right-click. */
@Composable
private fun EmptyVaultActions(onIntent: (VaultTreeIntent) -> Unit, untitledNote: String) {
    val untitledFolder = stringResource(resource = Res.string.tree_untitled_folder)

    Row(horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)) {
        NotekeaButton(
            text = stringResource(resource = Res.string.tree_new_note),
            onClick = { onIntent(VaultTreeIntent.OnNewNoteClick(baseName = untitledNote)) }
        )

        NotekeaButton(
            text = stringResource(resource = Res.string.tree_new_folder),
            onClick = { onIntent(VaultTreeIntent.OnNewFolderClick(baseName = untitledFolder)) },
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
                message = notesErrorMessage(
                    error = loadError,
                    platformConventions = state.platformConventions
                ),
                modifier = Modifier.padding(all = NotekeaDimensions.SpacingS),
                action = {
                    NotekeaButton(
                        text = stringResource(resource = Res.string.tree_retry),
                        onClick = { onIntent(VaultTreeIntent.OnRetryClick) },
                        style = NotekeaButtonStyle.SECONDARY
                    )
                }
            )
        }

        state.rows.isEmpty() -> {
            EmptyState(
                title = stringResource(resource = Res.string.tree_empty_title),
                message = stringResource(resource = Res.string.tree_empty_message),
                action = { EmptyVaultActions(onIntent = onIntent, untitledNote = untitledNote) }
            )
        }

        else -> {
            TreeList(state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun SidebarMessages(state: VaultTreeState, onIntent: (VaultTreeIntent) -> Unit) {
    val actionError = state.actionError

    val messageModifier = Modifier.padding(
        start = NotekeaDimensions.SpacingS,
        end = NotekeaDimensions.SpacingS,
        top = NotekeaDimensions.SpacingS
    )

    if (actionError != null || state.hasUnexpectedError) {
        val actionMessage = actionError?.let {
            notesErrorMessage(error = it, platformConventions = state.platformConventions)
        }

        ErrorBanner(
            message = actionMessage ?: stringResource(resource = Res.string.error_unexpected),
            modifier = messageModifier,
            onDismiss = { onIntent(VaultTreeIntent.OnErrorDismiss) }
        )
    }

    state.notice?.let { notice ->
        // A notice reports something that went well: it leaves by itself, and OK closes it sooner.
        LaunchedEffect(notice) {
            delay(timeMillis = NOTICE_VISIBLE_MILLIS)
            onIntent(VaultTreeIntent.OnNoticeDismiss)
        }

        Row(modifier = messageModifier, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = noticeText(notice = notice),
                modifier = Modifier.weight(weight = 1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            NotekeaButton(
                text = stringResource(resource = Res.string.tree_notice_dismiss),
                onClick = { onIntent(VaultTreeIntent.OnNoticeDismiss) },
                style = NotekeaButtonStyle.TEXT
            )
        }
    }
}

/** Up to three note names (`Welcome, 2026-10-20, Read mode`), then how many more. */
@Composable
private fun namedNotes(notes: List<String>): String {
    val shown = notes.take(n = NAMED_NOTES).joinToString(separator = NAME_SEPARATOR)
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
                namedNotes(notes = notice.notes)
            ),
            notice
                .skippedCount
                .takeIf { it > 0 }
                ?.let { pluralStringResource(Res.plurals.tree_links_skipped, it, it) }
        ).joinToString(separator = NOTICE_SEPARATOR)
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
    val loading = stringResource(resource = Res.string.tree_loading)

    Column(modifier = Modifier.semantics { contentDescription = loading }) {
        SKELETON_ROWS.forEach { (depth, fraction) ->
            NotekeaSkeletonRow(widthFraction = fraction, depth = depth)
        }
    }
}

@Composable
private fun SidebarPreviewFrame(state: VaultTreeState) {
    NotekeaPreviewThemes {
        Box(
            modifier = Modifier.width(
                width = state.sidebarWidthDp.dp
            ).height(height = PREVIEW_HEIGHT_DP.dp)
        ) { VaultSidebar(state = state, vaultName = TreePreviewData.VAULT_NAME, onIntent = {}) }
    }
}

@Preview
@Composable
private fun VaultSidebarPreview() {
    SidebarPreviewFrame(state = TreePreviewData.state())
}

@Preview
@Composable
private fun VaultSidebarLoadingPreview() {
    SidebarPreviewFrame(state = TreePreviewData.state().copy(isLoading = true))
}

@Preview
@Composable
private fun VaultSidebarEmptyPreview() {
    SidebarPreviewFrame(state = TreePreviewData.state().copy(rows = emptyList()))
}

@Preview
@Composable
private fun VaultSidebarErrorPreview() {
    SidebarPreviewFrame(
        state = TreePreviewData.state().copy(
            rows = emptyList(),
            loadError = NotesError.PermissionDenied(path = TreePreviewData.VAULT_PATH)
        )
    )
}

@Preview
@Composable
private fun VaultSidebarMessagesPreview() {
    SidebarPreviewFrame(
        state = TreePreviewData.state().copy(
            actionError = NotesError.NameTaken(name = "Arepas.md"),
            notice = TreeNotice.MovedToVaultTrash(name = "Reading list")
        )
    )
}
