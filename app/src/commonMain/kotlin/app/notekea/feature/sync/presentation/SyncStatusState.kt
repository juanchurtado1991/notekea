package app.notekea.feature.sync.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.SyncStatus

/** conflicts, gone and unreadable stay while the vault syncs again, so no banner blinks. */
data class SyncStatusState(
    val status: SyncStatus = SyncStatus.NotConfigured,
    val conflicts: List<RelativePath> = emptyList(),
    val review: ConflictReview? = null,
    val unfinished: List<RelativePath>? = null,
    val isRepairShown: Boolean = false,
    val gone: List<RelativePath> = emptyList(),
    val isGoneShown: Boolean = false,
    val unreadable: RelativePath? = null,
    val isTokenUnkept: Boolean = false,
    val leftOut: List<RelativePath> = emptyList()
)
