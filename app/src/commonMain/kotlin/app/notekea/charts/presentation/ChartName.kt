package app.notekea.charts.presentation

import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.RelativePath

/** A chart's name as the list, its tab and the status bar say it: its file's, without `.canvas`. */
val RelativePath.chartName: String
    get() = if (isChart) name.dropLast(n = ChartFile.EXTENSION.length) else name
