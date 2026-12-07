package app.notekea.charts.presentation.view

import androidx.compose.runtime.Immutable
import app.notekea.core.notes.domain.RelativePath

/** What a chart's card does: a click opens it; its menu opens, renames, duplicates, shows in files or deletes it. */
@Immutable
data class ChartCardActions(
    val onOpen: (RelativePath) -> Unit = {},
    val onRename: (RelativePath) -> Unit = {},
    // With the localized word a copy's name ends with.
    val onDuplicate: (RelativePath, String) -> Unit = { _, _ -> },
    val onReveal: (RelativePath) -> Unit = {},
    val onDelete: (RelativePath) -> Unit = {}
)
