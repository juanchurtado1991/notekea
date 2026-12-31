package app.notekea.feature.sync.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.designsystem.components.feedback.NotekeaStatusRing
import app.notekea.core.designsystem.components.layout.NotekeaStatusLabel
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.feature.sync.domain.SyncStatus
import app.notekea.resources.Res
import app.notekea.resources.sync_status_auth
import app.notekea.resources.sync_status_conflict
import app.notekea.resources.sync_status_failed
import app.notekea.resources.sync_status_gone
import app.notekea.resources.sync_status_interrupted
import app.notekea.resources.sync_status_offline
import app.notekea.resources.sync_status_pending
import app.notekea.resources.sync_status_syncing
import app.notekea.resources.sync_status_tooltip
import app.notekea.resources.sync_status_unknown
import app.notekea.resources.sync_status_unread
import app.notekea.resources.sync_status_unreadable
import app.notekea.resources.sync_status_up_to_date
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SyncStatusItem(status: SyncStatus, onClick: () -> Unit) {
    if (status == SyncStatus.NotConfigured) return

    val (icon, isProblem) = lookOf(status)

    val isSyncing = status == SyncStatus.Syncing

    NotekeaStatusLabel(
        textOf(status),
        icon = icon.takeUnless { isSyncing },
        iconTint = if (isProblem) MaterialTheme.colorScheme.error else null,
        tooltip = stringResource(Res.string.sync_status_tooltip),
        onClick = onClick,
        leading = if (isSyncing) ({ NotekeaStatusRing(null) }) else null
    )
}

@Composable
private fun textOf(status: SyncStatus): String = when (status) {
    SyncStatus.NotConfigured, SyncStatus.UpToDate -> {
        stringResource(Res.string.sync_status_up_to_date)
    }

    SyncStatus.Syncing -> {
        stringResource(Res.string.sync_status_syncing)
    }

    SyncStatus.Offline -> {
        stringResource(Res.string.sync_status_offline)
    }

    SyncStatus.AuthFailed -> {
        stringResource(Res.string.sync_status_auth)
    }

    is SyncStatus.Failed -> {
        stringResource(Res.string.sync_status_failed)
    }

    is SyncStatus.Unknown -> {
        stringResource(Res.string.sync_status_unknown)
    }

    is SyncStatus.Interrupted -> {
        stringResource(Res.string.sync_status_interrupted)
    }

    is SyncStatus.FolderUnreadable -> {
        stringResource(Res.string.sync_status_unreadable)
    }

    is SyncStatus.FilesUnread -> {
        pluralStringResource(Res.plurals.sync_status_unread, status.files.size, status.files.size)
    }

    is SyncStatus.NotesGone -> {
        stringResource(Res.string.sync_status_gone)
    }

    is SyncStatus.Pending -> {
        pluralStringResource(
            resource = Res.plurals.sync_status_pending,
            quantity = status.changes,
            status.changes
        )
    }

    is SyncStatus.Conflict -> {
        pluralStringResource(
            resource = Res.plurals.sync_status_conflict,
            quantity = status.notes.size,
            status.notes.size
        )
    }
}

private fun lookOf(status: SyncStatus): Pair<ImageVector, Boolean> = when (status) {
    SyncStatus.NotConfigured, SyncStatus.UpToDate -> {
        NotekeaIcons.SyncUpToDate to false
    }

    SyncStatus.Syncing -> {
        NotekeaIcons.Syncing to false
    }

    is SyncStatus.Pending -> {
        NotekeaIcons.SyncPending to false
    }

    SyncStatus.Offline -> {
        NotekeaIcons.SyncOffline to false
    }

    SyncStatus.AuthFailed,
    is SyncStatus.Failed,
    is SyncStatus.Unknown,
    is SyncStatus.Interrupted,
    is SyncStatus.FolderUnreadable,
    is SyncStatus.FilesUnread,
    is SyncStatus.NotesGone -> {
        NotekeaIcons.SyncProblem to true
    }

    is SyncStatus.Conflict -> {
        NotekeaIcons.SyncConflict to true
    }
}
