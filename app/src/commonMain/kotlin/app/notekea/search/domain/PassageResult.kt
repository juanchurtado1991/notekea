package app.notekea.search.domain

import app.notekea.core.notes.domain.NoteEntry

data class PassageResult(
    val note: NoteEntry,
    val snippet: String,
    val ranges: List<IntRange>,
    val range: IntRange,
    val heading: String?
)
