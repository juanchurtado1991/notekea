package app.notekea.charts.presentation

import app.notekea.core.notes.domain.RelativePath

sealed interface ChartsEffect {
    data class OpenChart(val path: RelativePath) : ChartsEffect

    /** The chart at [path] takes the file name [name], as the vault's tree renames: its links follow. */
    data class Rename(
        val path: RelativePath,
        val name: String
    ) : ChartsEffect

    /** The change made to the chart at [path], whose file was changed meanwhile, is in [copy], beside it. */
    data class UnsavedKept(
        val path: RelativePath,
        val copy: RelativePath
    ) : ChartsEffect

    data class Reveal(val path: RelativePath) : ChartsEffect

    /** The chart at [path], its deletion confirmed, goes to the trash. */
    data class MoveToTrash(val path: RelativePath) : ChartsEffect
}
