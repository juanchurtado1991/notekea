package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/**
 * [skipped] notes were changed meanwhile or locked; each rewritten note's prior text lets an editor with unsaved edits
 * carry the rewrite over.
 */
data class LinkUpdateResult(
    val updated: List<RelativePath>,
    val skipped: List<RelativePath>,
    val originals: Map<RelativePath, String> = emptyMap()
) {
    val updatedCount: Int get() = updated.size
}
