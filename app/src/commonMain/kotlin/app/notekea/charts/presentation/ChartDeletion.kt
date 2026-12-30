package app.notekea.charts.presentation

import app.notekea.core.notes.domain.RelativePath

data class ChartDeletion(val path: RelativePath, val usedBy: List<RelativePath>)
