package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.notes.domain.RelativePath

data class StepTargets(
    val notes: List<RelativePath> = emptyList(),
    val pages: List<ReadPage> = emptyList(),
    val folder: RelativePath? = null,
    val target: RelativePath? = null,
    val template: RelativePath? = null
)
