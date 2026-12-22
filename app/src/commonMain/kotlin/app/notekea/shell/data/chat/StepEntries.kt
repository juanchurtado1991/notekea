package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.notes.domain.RelativePath

/** What a move or a trash step acts on: its folder, or else its notes. */
internal val ActionStep.entries: List<RelativePath>
    get() = listOfNotNull(folder).ifEmpty { notes }

/** What a rename step renames: its folder, or its one note; null when it names neither. */
internal val ActionStep.renamed: RelativePath?
    get() = folder ?: notes.singleOrNull()
