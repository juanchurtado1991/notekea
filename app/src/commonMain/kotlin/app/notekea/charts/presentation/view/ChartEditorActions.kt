package app.notekea.charts.presentation.view

import app.notekea.charts.domain.ChartEdit

/** What the chart editor asks of the chart it shows: a change ([onEdit]), Undo and Redo, and a drag's end. */
class ChartEditorActions(
    val onEdit: (ChartEdit) -> Unit,
    val onUndo: () -> Unit = {},
    val onRedo: () -> Unit = {},
    val onDragEnd: () -> Unit = {}
)
