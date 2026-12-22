package app.notekea.shell.presentation.tabs

import app.notekea.core.notes.domain.RelativePath

internal data class DocumentReveal(
    val path: RelativePath,
    val range: IntRange,
    val count: Int
)
