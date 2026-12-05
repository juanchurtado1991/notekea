package app.notekea.charts.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A chart as the chat writes it: steps and arrows a line each, list marks left out. */
class ChartScriptTest {
    @Test
    fun `steps and arrows with their labels make the chart, list marks aside`() {
        val chart =
            ChartScript.chartOf(script = "1. Pedido\n- ¿Pagó?\nPedido -> ¿Pagó?\n¿Pagó? -> Enviar: sí")

        val boxes = chart?.nodes?.map { "${it.text} ${it.shape}" }
        val arrows = chart?.edges?.map { "${it.from}>${it.to} ${it.label}" }

        val expected =
            listOf("Pedido ROUNDED", "¿Pagó? DIAMOND", "Enviar ROUNDED", "n1>n2 ", "n2>n3 sí")

        assertEquals(
            expected = expected,
            actual = boxes.orEmpty() + arrows.orEmpty()
        )
    }

    @Test
    fun `a script with no step is no chart`() {
        assertNull(actual = ChartScript.chartOf(script = " \n- \n"))
    }

    // The Mac's probe of the charts PR: the E4B's last call listed the steps alone, and the chart had no arrow.
    @Test
    fun `steps with no arrow follow each other in their order`() {
        val chart = ChartScript.chartOf(script = "Llega el pedido\nRevisar el pago\nEnviar")
        val arrows = chart?.edges?.map { "${it.from}>${it.to}" }

        assertEquals(
            expected = listOf("n1>n2", "n2>n3"),
            actual = arrows
        )
    }
}
