package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.RelativePath

/**
 * The notes a query's folder or tag chose when it found nothing: the [properties] they do have, most written first, and
 * those of the query none of them has a value for ([lacking]), with the [notes] the rest of the query finds.
 */
data class NearbyNotes(
    val properties: List<String>,
    val lacking: List<String> = emptyList(),
    val notes: List<RelativePath> = emptyList()
)
