package app.notekea.search.domain

import app.notekea.core.notes.domain.RelativePath

data class SkippedNote(
    val path: RelativePath,
    val reason: SkipReason,
    val cause: Throwable? = null
)
