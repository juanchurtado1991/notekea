package app.notekea.search.domain

import app.notekea.core.notes.domain.NoteEntry

data class ContentSearchResult(
    val note: NoteEntry,
    val ranges: List<IntRange>,
    val matchCount: Int,
    val snippet: String?,
    val line: IntRange? = null
)
