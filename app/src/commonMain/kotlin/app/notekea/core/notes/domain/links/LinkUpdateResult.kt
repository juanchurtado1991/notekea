package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/** The notes whose links were [updated], and those [skipped]: changed meanwhile, locked or unreadable. */
data class LinkUpdateResult(
    val updated: List<RelativePath>,
    val skipped: List<RelativePath>
) {
    val updatedCount: Int get() = updated.size
}
