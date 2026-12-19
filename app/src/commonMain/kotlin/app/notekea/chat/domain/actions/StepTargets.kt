package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.notes.domain.RelativePath

/** What a step names, found in the vault, and the web pages the turn read that a note is written from. */
data class StepTargets(
    val notes: List<RelativePath> = emptyList(),
    val pages: List<ReadPage> = emptyList(),
    val folder: RelativePath? = null,
    val target: RelativePath? = null,
    val template: RelativePath? = null
)
