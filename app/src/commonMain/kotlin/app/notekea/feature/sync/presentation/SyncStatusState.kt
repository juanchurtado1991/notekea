package app.notekea.feature.sync.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.SyncStatus

/** conflicts stay while the vault syncs again, so the banner does not blink. */
data class SyncStatusState(
    val status: SyncStatus = SyncStatus.NotConfigured,
    val conflicts: List<RelativePath> = emptyList(),
    val review: ConflictReview? = null,
    val unfinished: List<RelativePath>? = null,
    val isRepairShown: Boolean = false,
    val leftOut: List<RelativePath> = emptyList()
)
