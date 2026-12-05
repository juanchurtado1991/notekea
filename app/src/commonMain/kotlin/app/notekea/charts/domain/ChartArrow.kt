package app.notekea.charts.domain

/** An arrow as the chat writes it: from one box to another by their words, with its [label]. */
data class ChartArrow(
    val from: String,
    val to: String,
    val label: String = ""
)
