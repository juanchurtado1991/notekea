package app.notekea.search.domain

import app.notekea.core.notes.domain.RelativePath

/** A note an indexing run left out; [cause] is the unexpected failure, if any. */
data class SkippedNote(
    val path: RelativePath,
    val reason: SkipReason,
    val cause: Throwable? = null
)
