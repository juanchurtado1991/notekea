package app.notekea.core.notes.domain.links

/** Why one note's rewrite was not written. */
sealed interface RewriteProblem {
    /** The note's text is no longer what the rewrite was planned from: it was left alone, never overwritten. */
    data object Changed : RewriteProblem

    /** The note was as planned from, but writing it failed on disk. */
    data object NotWritten : RewriteProblem
}
