package app.notekea.sync.presentation

import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.SyncStatus

/** [conflicts] stay while the vault syncs again, so the banner does not blink. */
data class SyncStatusState(
    val status: SyncStatus = SyncStatus.NotConfigured,
    val conflicts: List<RelativePath> = emptyList(),
    val review: ConflictReview? = null,
    // The files changed here while the vault is left in the middle of a merge; null when it is not.
    val unfinished: List<RelativePath>? = null,
    val isRepairShown: Boolean = false,
    // The files a commit left out for their size that the person has not been told of; the dialog shows while any.
    val leftOut: List<RelativePath> = emptyList()
)
