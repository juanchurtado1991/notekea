package app.notekea.graph.presentation.viewmodel

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelHost
import app.notekea.graph.domain.NoteGraph
import app.notekea.graph.presentation.model.GraphEffect
import app.notekea.graph.presentation.model.GraphState

internal interface GraphHost : ViewModelHost<GraphState, GraphEffect> {
    val notes: Map<RelativePath, NoteEntry>
    var graph: NoteGraph?

    fun change(transform: (GraphState) -> GraphState)
}
