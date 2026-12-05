package app.notekea.charts.presentation.view

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartArrow
import app.notekea.charts.domain.ChartLayout

/** A small chart the previews draw: an order, a decision and two ends. */
internal object ChartSamples {
    val ORDERS: Chart = ChartLayout.of(
        steps = listOf("Order", "Paid?", "Send", "Remind"),
        arrows = listOf(
            ChartArrow(from = "Order", to = "Paid?"),
            ChartArrow(from = "Paid?", to = "Send", label = "yes"),
            ChartArrow(from = "Paid?", to = "Remind", label = "no")
        )
    )
}
