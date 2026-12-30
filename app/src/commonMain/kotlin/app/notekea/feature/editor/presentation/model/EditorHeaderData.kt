package app.notekea.feature.editor.presentation.model

import app.notekea.core.notes.domain.templates.DayNeighbors

internal data class EditorHeaderData(val dayNeighbors: DayNeighbors?, val isBookmarked: Boolean = false)
