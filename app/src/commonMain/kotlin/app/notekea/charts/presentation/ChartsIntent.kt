package app.notekea.charts.presentation

import app.notekea.charts.domain.ChartEdit
import app.notekea.core.notes.domain.RelativePath

sealed interface ChartsIntent {
    /** The vault's `.canvas` files, as its tree has them. */
    data class OnFilesChange(val paths: List<RelativePath>) : ChartsIntent

    /** Whether the Charts list shows, and the charts open in a tab: read only then. */
    data class OnShownChange(
        val isListShown: Boolean,
        val open: Set<RelativePath>
    ) : ChartsIntent

    /** New chart: an empty one, opened in a tab. */
    data object OnCreate : ChartsIntent

    data class OnOpen(val path: RelativePath) : ChartsIntent

    /** A note shows the chart at [path]: read once, and again when the vault's files change. */
    data class OnEmbed(val path: RelativePath) : ChartsIntent

    /** Undo in the chart at [path]'s editor. */
    data class OnUndo(val path: RelativePath) : ChartsIntent

    data class OnRedo(val path: RelativePath) : ChartsIntent

    /** A drag in the chart at [path] ended: its moves were one step. */
    data class OnDragEnd(val path: RelativePath) : ChartsIntent

    /** A change made in the chart at [path]'s editor, saved a moment after. */
    data class OnEdit(
        val path: RelativePath,
        val edit: ChartEdit
    ) : ChartsIntent
}
