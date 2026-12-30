package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.RelativePath

internal val ActionStep.entries: List<RelativePath>
    get() = listOfNotNull(folder).ifEmpty { notes }

internal val ActionStep.renamed: RelativePath?
    get() = folder ?: notes.singleOrNull()
