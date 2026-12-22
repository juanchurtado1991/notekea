package app.notekea.editor.presentation.model

import app.notekea.core.notes.domain.templates.DayNeighbors

/**
 * What the note's header shows besides the editor's state: a daily note's [dayNeighbors] and whether it [isBookmarked].
 */
internal data class EditorHeaderData(
    val dayNeighbors: DayNeighbors?,
    val isBookmarked: Boolean = false
)
