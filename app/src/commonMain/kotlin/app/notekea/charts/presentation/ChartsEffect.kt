package app.notekea.charts.presentation

import app.notekea.core.notes.domain.RelativePath

sealed interface ChartsEffect {
    /** The chart at [path] opens in a tab. */
    data class OpenChart(val path: RelativePath) : ChartsEffect
}
