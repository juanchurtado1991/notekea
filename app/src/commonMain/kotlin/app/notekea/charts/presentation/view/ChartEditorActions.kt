package app.notekea.charts.presentation.view

import app.notekea.charts.domain.ChartEdit

class ChartEditorActions(
    val onEdit: (ChartEdit) -> Unit,
    val onUndo: () -> Unit = {},
    val onRedo: () -> Unit = {},
    val onDragEnd: () -> Unit = {}
)
