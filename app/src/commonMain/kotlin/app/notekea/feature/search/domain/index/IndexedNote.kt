package app.notekea.feature.search.domain.index

import app.notekea.core.notes.domain.files.NoteFile

data class IndexedNote(
    val file: NoteFile,
    val contentHash: String,
    val version: String,
    val skipReason: SkipReason? = null
)
