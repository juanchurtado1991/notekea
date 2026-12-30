package app.notekea.feature.sync.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.RepairChoice

sealed interface SyncStatusIntent {
    data object OnOpenSettings : SyncStatusIntent

    data class OnReview(val note: RelativePath) : SyncStatusIntent

    data class OnChoose(val choice: ConflictChoice) : SyncStatusIntent

    data object OnReviewDismiss : SyncStatusIntent

    data object OnRepairShow : SyncStatusIntent

    data object OnRepairDismiss : SyncStatusIntent

    data class OnRepair(val choice: RepairChoice) : SyncStatusIntent

    data object OnLeftOutDismiss : SyncStatusIntent
}
