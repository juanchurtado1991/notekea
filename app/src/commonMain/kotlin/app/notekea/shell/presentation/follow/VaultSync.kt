package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.notekea.core.ui.window.LocalWindowDialogs
import app.notekea.core.ui.window.WindowDialog
import app.notekea.feature.ai.presentation.download.ModelDownloadViewModel
import app.notekea.feature.clips.presentation.WebUpdateStatus
import app.notekea.feature.search.presentation.index.SearchIndexViewModel
import app.notekea.feature.sync.presentation.ConflictBanner
import app.notekea.feature.sync.presentation.ConflictDialog
import app.notekea.feature.sync.presentation.GoneDialog
import app.notekea.feature.sync.presentation.KeptHereDialog
import app.notekea.feature.sync.presentation.LargeFilesDialog
import app.notekea.feature.sync.presentation.RepairBanner
import app.notekea.feature.sync.presentation.RepairDialog
import app.notekea.feature.sync.presentation.SyncStatusEffect
import app.notekea.feature.sync.presentation.SyncStatusIntent
import app.notekea.feature.sync.presentation.SyncStatusItem
import app.notekea.feature.sync.presentation.SyncStatusViewModel
import app.notekea.feature.sync.presentation.SyncStopBanner

@Composable
internal fun SyncStatusOf(sync: SyncStatusViewModel) {
    val state by sync.state.collectAsState()
    val dialogs = LocalWindowDialogs.current

    LaunchedEffect(sync) {
        sync.effects.collect { effect ->
            when (effect) {
                SyncStatusEffect.OpenSettings -> dialogs.show(WindowDialog.SYNC)
            }
        }
    }

    SyncStatusItem(state.status, { sync.onIntent(SyncStatusIntent.OnOpenSettings) })
}

@Composable
internal fun VaultStatusOf(
    sync: SyncStatusViewModel,
    searchIndex: SearchIndexViewModel,
    modelDownload: ModelDownloadViewModel
) {
    LocalVaultClips.current?.let {
        val clips by it.state.collectAsState()
        WebUpdateStatus(clips.update, it::onIntent)
    }

    SyncStatusOf(sync)
    AiStatusOf(searchIndex, modelDownload)
}

@Composable
internal fun SyncConflictsOf(sync: SyncStatusViewModel) {
    val state by sync.state.collectAsState()

    ConflictBanner(state.conflicts, { sync.onIntent(SyncStatusIntent.OnReview(it)) })

    RepairBanner(state.unfinished != null, { sync.onIntent(SyncStatusIntent.OnRepairShow) })

    SyncStopBanner(state, sync::onIntent)

    if (state.isGoneShown) {
        GoneDialog(
            state.gone,
            { sync.onIntent(SyncStatusIntent.OnGoneChoose(it)) },
            { sync.onIntent(SyncStatusIntent.OnGoneDismiss) }
        )
    }

    if (state.isRepairShown) {
        RepairDialog(
            state.unfinished.orEmpty(),
            { sync.onIntent(SyncStatusIntent.OnRepair(it)) },
            { sync.onIntent(SyncStatusIntent.OnRepairDismiss) }
        )
    }

    if (state.leftOut.isNotEmpty()) {
        LargeFilesDialog(state.leftOut, { sync.onIntent(SyncStatusIntent.OnLeftOutDismiss) })
    }

    if (state.keptHere.isNotEmpty()) {
        KeptHereDialog(state.keptHere, { sync.onIntent(SyncStatusIntent.OnKeptHereSettle(it)) })
    }

    state.review?.let { review ->
        ConflictDialog(
            review,
            { sync.onIntent(SyncStatusIntent.OnChoose(it)) },
            { sync.onIntent(SyncStatusIntent.OnReviewDismiss) }
        )
    }
}
