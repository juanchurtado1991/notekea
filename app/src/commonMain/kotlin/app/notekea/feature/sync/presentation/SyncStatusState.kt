package app.notekea.feature.sync.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.SyncStatus

/** conflicts, gone, unreadable and unread stay while the vault syncs again, so no banner blinks. */
data class SyncStatusState(
    val status: SyncStatus = SyncStatus.NotConfigured,
    val conflicts: List<RelativePath> = emptyList(),
    val review: ConflictReview? = null,
    val unfinished: List<RelativePath>? = null,
    val isRepairShown: Boolean = false,
    val gone: List<RelativePath> = emptyList(),
    val isGoneShown: Boolean = false,
    val unreadable: RelativePath? = null,
    val unread: List<RelativePath> = emptyList(),
    val isTokenUnkept: Boolean = false,
    val leftOut: List<RelativePath> = emptyList(),
    val keptHere: List<RelativePath> = emptyList()
)
