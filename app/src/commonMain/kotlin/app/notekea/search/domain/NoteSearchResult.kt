package app.notekea.search.domain

import app.notekea.core.notes.domain.NoteEntry

data class NoteSearchResult(
    val note: NoteEntry,
    val field: NoteMatchField,
    val text: String,
    val ranges: List<IntRange>
)
