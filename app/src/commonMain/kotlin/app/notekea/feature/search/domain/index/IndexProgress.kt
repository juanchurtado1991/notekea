package app.notekea.feature.search.domain.index

import app.notekea.core.notes.domain.index.IndexRunError

data class IndexProgress(
    val total: Int,
    val done: Int = 0,
    val indexed: Int = 0,
    val skipped: List<SkippedNote> = emptyList(),
    val isFinished: Boolean = false,
    val error: IndexRunError? = null
)
