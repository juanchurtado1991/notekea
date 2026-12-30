package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

data class LinkUpdateResult(val updated: List<RelativePath>, val skipped: List<RelativePath>) {
    val updatedCount: Int get() = updated.size
}
