package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/** Whether the Markdown target was written relative to the linking note's folder. */
data class ResolvedLink(
    val target: RelativePath,
    val isRelativeToSource: Boolean
)
