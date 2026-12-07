package app.notekea.charts.presentation

import app.notekea.core.notes.domain.RelativePath

sealed interface ChartsEffect {
    /** The chart at [path] opens in a tab. */
    data class OpenChart(val path: RelativePath) : ChartsEffect

    /** The chart at [path] takes the file name [name], as the vault's tree renames: its links follow. */
    data class Rename(
        val path: RelativePath,
        val name: String
    ) : ChartsEffect

    /** The vault's tree shows the chart at [path]. */
    data class Reveal(val path: RelativePath) : ChartsEffect

    /** The chart at [path], its deletion confirmed, goes to the trash. */
    data class MoveToTrash(val path: RelativePath) : ChartsEffect
}
