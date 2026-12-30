package app.notekea.feature.charts.presentation.view

import app.notekea.feature.charts.domain.ChartEdit

class ChartEditorActions(
    val onEdit: (ChartEdit) -> Unit,
    val onUndo: () -> Unit = {},
    val onRedo: () -> Unit = {},
    val onDragEnd: () -> Unit = {}
)
