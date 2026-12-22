package app.notekea.search.domain

import app.notekea.core.notes.domain.NoteFile

/**
 * A note as the search index holds it: its [file] when indexed, the [contentHash] of that text, and the index
 * [version]. A note left out on purpose is held too, with its [skipReason], so it is not read again until it changes.
 */
data class IndexedNote(
    val file: NoteFile,
    val contentHash: String,
    val version: String,
    val skipReason: SkipReason? = null
)
