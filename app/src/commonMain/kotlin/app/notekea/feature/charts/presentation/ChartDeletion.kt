package app.notekea.feature.charts.presentation

import app.notekea.core.common.files.RelativePath

data class ChartDeletion(val path: RelativePath, val usedBy: List<RelativePath>)
