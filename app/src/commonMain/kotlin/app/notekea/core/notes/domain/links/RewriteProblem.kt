package app.notekea.core.notes.domain.links

sealed interface RewriteProblem {
    /** Left alone, never overwritten. */
    data object Changed : RewriteProblem

    /** The note was as planned from, but writing it failed on disk. */
    data object NotWritten : RewriteProblem

    /** The note writes what was to change in a way that cannot be read, so it was left as it is. */
    data object Unreadable : RewriteProblem
}
