package app.notekea.feature.search.domain

import app.notekea.core.notes.domain.files.NoteEntry

data class PassageResult(
    val note: NoteEntry,
    val snippet: String,
    val ranges: List<IntRange>,
    val range: IntRange,
    val heading: String?
)
