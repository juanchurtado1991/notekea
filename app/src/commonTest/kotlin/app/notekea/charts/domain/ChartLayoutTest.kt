package app.notekea.charts.domain

import app.notekea.charts.domain.ChartShape.BOX
import app.notekea.charts.domain.ChartShape.DIAMOND
import app.notekea.charts.domain.ChartShape.ROUNDED
import kotlin.test.Test
import kotlin.test.assertEquals

/** A flowchart the chat describes, laid out by the code: rows by the arrows, shapes by the words. */
class ChartLayoutTest {
    private val chart = ChartLayout.of(
        steps = listOf(ORDER, PAID, SEND, REMIND),
        arrows = listOf(
            ChartArrow(from = ORDER, to = PAID),
            ChartArrow(from = PAID, to = SEND, label = "sí"),
            ChartArrow(from = PAID, to = REMIND, label = "no"),
            ChartArrow(from = REMIND, to = PAID)
        )
    )

    @Test
    fun `each box is a row below the boxes its arrows come from, a loop back moving nothing`() {
        val rows = chart.nodes.map { "${it.text} ${it.y}" }
        val expected = listOf("$ORDER 0", "$PAID 130", "$SEND 260", "$REMIND 260")
        assertEquals(expected = expected, actual = rows)
    }

    @Test
    fun `a question is a decision, the first box and a box no arrow leaves are ends`() {
        val shapes = chart.nodes.map { it.shape }
        val expected = listOf(ROUNDED, DIAMOND, ROUNDED, BOX)
        assertEquals(expected = expected, actual = shapes)
    }

    @Test
    fun `the arrows keep their labels between the boxes' ids`() {
        val arrows = chart.edges.map { listOf(it.from, it.to, it.label) }

        val expected = listOf(
            listOf("n1", "n2", ""),
            listOf("n2", "n3", "sí"),
            listOf("n2", "n4", "no"),
            listOf("n4", "n2", "")
        )

        assertEquals(expected = expected, actual = arrows)
    }

    private companion object {
        const val ORDER = "Pedido"
        const val PAID = "¿Pagó?"
        const val SEND = "Enviar"
        const val REMIND = "Recordar el pago"
    }
}
