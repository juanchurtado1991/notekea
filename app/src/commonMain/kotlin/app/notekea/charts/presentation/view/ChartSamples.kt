package app.notekea.charts.presentation.view

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartArrow
import app.notekea.charts.domain.ChartLayout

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
