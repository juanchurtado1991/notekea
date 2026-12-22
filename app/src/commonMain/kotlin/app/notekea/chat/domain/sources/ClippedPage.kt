package app.notekea.chat.domain.sources

import app.notekea.core.notes.domain.RelativePath

/** A page just clipped to answer a question: the note it became ([path]) and its [text]. */
data class ClippedPage(
    val path: RelativePath,
    val text: String
)
