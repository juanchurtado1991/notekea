package app.notekea.feature.graph.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.ui.mvi.ViewModelHost
import app.notekea.feature.graph.domain.NoteGraph
import app.notekea.feature.graph.presentation.model.GraphEffect
import app.notekea.feature.graph.presentation.model.GraphState

internal interface GraphHost : ViewModelHost<GraphState, GraphEffect> {
    val notes: Map<RelativePath, NoteEntry>
    var graph: NoteGraph?

    fun change(transform: (GraphState) -> GraphState)
}
