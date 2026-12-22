package app.notekea.chat.domain.writing

import app.notekea.core.notes.domain.RelativePath

data class NoteDraft(
    val path: RelativePath,
    val text: String
)
