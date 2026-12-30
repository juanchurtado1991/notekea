package app.notekea.charts.presentation

import app.notekea.core.notes.domain.RelativePath

sealed interface ChartsEffect {
    data class OpenChart(val path: RelativePath) : ChartsEffect

    data class Rename(val path: RelativePath, val name: String) : ChartsEffect

    data class UnsavedKept(val path: RelativePath, val copy: RelativePath) : ChartsEffect

    data class Reveal(val path: RelativePath) : ChartsEffect

    data class MoveToTrash(val path: RelativePath) : ChartsEffect
}
