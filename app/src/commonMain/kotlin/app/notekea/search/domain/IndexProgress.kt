package app.notekea.search.domain

import app.notekea.core.notes.domain.index.IndexRunError

/**
 * How an indexing run goes: [done] of [total] notes (those indexed before count, so a resumed run goes on), how many it
 * [indexed] again, the notes it [skipped], and once it ends whether it [isFinished] or stopped on an [error].
 */
data class IndexProgress(
    val total: Int,
    val done: Int = 0,
    val indexed: Int = 0,
    val skipped: List<SkippedNote> = emptyList(),
    val isFinished: Boolean = false,
    val error: IndexRunError? = null
)
