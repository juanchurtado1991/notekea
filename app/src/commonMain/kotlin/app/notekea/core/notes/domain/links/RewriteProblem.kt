package app.notekea.core.notes.domain.links

sealed interface RewriteProblem {
    /** Left alone, never overwritten. */
    data object Changed : RewriteProblem

    /** The note was as planned from, but writing it failed on disk. */
    data object NotWritten : RewriteProblem
}
