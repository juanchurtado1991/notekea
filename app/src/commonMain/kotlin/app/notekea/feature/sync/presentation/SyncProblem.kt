package app.notekea.feature.sync.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.NotekeaSectionHeader
import app.notekea.core.designsystem.components.feedback.ErrorBanner
import app.notekea.core.designsystem.components.layout.NotekeaFold
import app.notekea.feature.sync.domain.SyncError
import app.notekea.resources.Res
import app.notekea.resources.sync_error_address
import app.notekea.resources.sync_error_auth
import app.notekea.resources.sync_error_busy
import app.notekea.resources.sync_error_details
import app.notekea.resources.sync_error_failed
import app.notekea.resources.sync_error_files
import app.notekea.resources.sync_error_interrupted
import app.notekea.resources.sync_error_not_found
import app.notekea.resources.sync_error_not_secure
import app.notekea.resources.sync_error_offline
import app.notekea.resources.sync_error_refused
import app.notekea.resources.sync_error_same_names
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SyncProblem(error: SyncError) {
    ErrorBanner(messageOf(error))

    detailsOf(error)?.let { Details(it) }
}

@Composable
private fun Details(text: String) {
    var isOpen by remember(text) { mutableStateOf(false) }

    Column {
        NotekeaSectionHeader(
            stringResource(Res.string.sync_error_details),
            isOpen = isOpen,
            onToggle = { isOpen = !isOpen }
        )

        NotekeaFold(isOpen) {
            SelectionContainer { NotekeaMutedText(text) }
        }
    }
}

private fun detailsOf(error: SyncError): String? = when (error) {
    is SyncError.Failed -> error.message
    is SyncError.Refused -> error.message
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
    SyncError.FilesBlocked -> stringResource(Res.string.sync_error_files)
    SyncError.Interrupted -> stringResource(Res.string.sync_error_interrupted)
    is SyncError.SameNames -> stringResource(Res.string.sync_error_same_names, error.names.joinToString())
    is SyncError.Refused -> stringResource(Res.string.sync_error_refused)
    is SyncError.Failed -> stringResource(Res.string.sync_error_failed)
}
