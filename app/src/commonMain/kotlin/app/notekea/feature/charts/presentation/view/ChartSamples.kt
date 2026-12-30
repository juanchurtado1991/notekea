package app.notekea.feature.charts.presentation.view

import app.notekea.feature.charts.domain.Chart
import app.notekea.feature.charts.domain.ChartArrow
import app.notekea.feature.charts.domain.ChartLayout

internal object ChartSamples {
    val ORDERS: Chart = ChartLayout.of(
        listOf("Order", "Paid?", "Send", "Remind"),
        listOf(
            ChartArrow("Order", "Paid?"),
            ChartArrow("Paid?", "Send", "yes"),
            ChartArrow("Paid?", "Remind", "no")
        )
    )
}
