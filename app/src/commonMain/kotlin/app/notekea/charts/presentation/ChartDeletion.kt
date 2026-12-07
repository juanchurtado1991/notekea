package app.notekea.charts.presentation

import app.notekea.core.notes.domain.RelativePath

/** A chart asked to go to the trash, [path], and the notes that show it: they will show it as missing. */
data class ChartDeletion(
    val path: RelativePath,
    val usedBy: List<RelativePath>
)
