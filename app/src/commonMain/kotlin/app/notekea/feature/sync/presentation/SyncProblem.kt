package app.notekea.feature.sync.presentation

import androidx.compose.runtime.Composable
import app.notekea.core.designsystem.components.feedback.ErrorBanner
import app.notekea.core.ui.errors.ErrorDetails
import app.notekea.feature.sync.domain.SyncError
import app.notekea.resources.Res
import app.notekea.resources.sync_error_address
import app.notekea.resources.sync_error_another_notekea
import app.notekea.resources.sync_error_auth
import app.notekea.resources.sync_error_branch_taken
import app.notekea.resources.sync_error_busy
import app.notekea.resources.sync_error_failed
import app.notekea.resources.sync_error_files
import app.notekea.resources.sync_error_interrupted
import app.notekea.resources.sync_error_left_by_git
import app.notekea.resources.sync_error_linked_copy
import app.notekea.resources.sync_error_long_names
import app.notekea.resources.sync_error_no_branch
import app.notekea.resources.sync_error_not_found
import app.notekea.resources.sync_error_not_secure
import app.notekea.resources.sync_error_offline
import app.notekea.resources.sync_error_refused
import app.notekea.resources.sync_error_same_names
import app.notekea.resources.sync_error_unknown
import app.notekea.resources.sync_gone_connecting
import app.notekea.resources.sync_unreadable_banner
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SyncProblem(error: SyncError, isUnknown: Boolean = false) {
    // Git gave no cause with words of its own, and the sync itself may have ended well.
    val isOnlyUnknown = isUnknown && error is SyncError.Failed
    ErrorBanner(if (isOnlyUnknown) stringResource(Res.string.sync_error_unknown) else messageOf(error))

    detailsOf(error)?.let { ErrorDetails(it) }
}

private fun detailsOf(error: SyncError): String? = when (error) {
    is SyncError.Failed -> error.message
    is SyncError.Refused -> error.message
    is SyncError.FilesBlocked -> error.message
    else -> null
}

@Composable
private fun messageOf(error: SyncError): String = when (error) {
    SyncError.AuthFailed -> stringResource(Res.string.sync_error_auth)
    SyncError.Offline -> stringResource(Res.string.sync_error_offline)
    SyncError.BadAddress -> stringResource(Res.string.sync_error_address)
    SyncError.NotFound -> stringResource(Res.string.sync_error_not_found)
    SyncError.NotSecure -> stringResource(Res.string.sync_error_not_secure)
    SyncError.Busy -> stringResource(Res.string.sync_error_busy)
    is SyncError.FilesBlocked -> stringResource(Res.string.sync_error_files)
    SyncError.Interrupted -> stringResource(Res.string.sync_error_interrupted)
    SyncError.LeftByGit -> stringResource(Res.string.sync_error_left_by_git)
    SyncError.LinkedCopy -> stringResource(Res.string.sync_error_linked_copy)
    is SyncError.SameNames -> stringResource(Res.string.sync_error_same_names, error.names.joinToString())
    is SyncError.FolderUnreadable -> stringResource(Res.string.sync_unreadable_banner, error.folder.value)
    is SyncError.NotesGone -> stringResource(Res.string.sync_gone_connecting)
    is SyncError.Refused -> stringResource(Res.string.sync_error_refused)
    SyncError.NoBranch -> stringResource(Res.string.sync_error_no_branch)
    is SyncError.BranchTaken -> stringResource(Res.string.sync_error_branch_taken, error.current, error.taken)
    SyncError.AnotherNotekea -> stringResource(Res.string.sync_error_another_notekea)
    is SyncError.LongNames -> stringResource(Res.string.sync_error_long_names, error.names.joinToString())
    is SyncError.Failed -> stringResource(Res.string.sync_error_failed)
}
