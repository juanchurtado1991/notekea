package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.writing.ReadPage

data class StepTargets(
    val notes: List<RelativePath> = emptyList(),
    val pages: List<ReadPage> = emptyList(),
    val folder: RelativePath? = null,
    val target: RelativePath? = null,
    val template: RelativePath? = null
)
