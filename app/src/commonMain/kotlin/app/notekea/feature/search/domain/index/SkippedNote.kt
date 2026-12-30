package app.notekea.feature.search.domain.index

import app.notekea.core.common.files.RelativePath

data class SkippedNote(
    val path: RelativePath,
    val reason: SkipReason,
    val cause: Throwable? = null
)
