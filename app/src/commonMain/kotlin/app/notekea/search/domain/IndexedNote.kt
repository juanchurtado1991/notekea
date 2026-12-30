package app.notekea.search.domain

import app.notekea.core.notes.domain.NoteFile

data class IndexedNote(
    val file: NoteFile,
    val contentHash: String,
    val version: String,
    val skipReason: SkipReason? = null
)
