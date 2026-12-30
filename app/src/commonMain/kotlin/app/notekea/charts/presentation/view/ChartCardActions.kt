package app.notekea.charts.presentation.view

import androidx.compose.runtime.Immutable
import app.notekea.core.notes.domain.RelativePath

@Immutable
data class ChartCardActions(
    val onOpen: (RelativePath) -> Unit = {},
    val onRename: (RelativePath) -> Unit = {},
    val onDuplicate: (RelativePath, String) -> Unit = { _, _ -> },
    val onReveal: (RelativePath) -> Unit = {},
    val onDelete: (RelativePath) -> Unit = {}
)
