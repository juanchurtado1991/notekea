package app.notekea.charts.domain

import app.notekea.charts.domain.ChartShape.BOX
import app.notekea.charts.domain.ChartShape.DIAMOND
import app.notekea.charts.domain.ChartShape.ROUNDED
import kotlin.test.Test
import kotlin.test.assertEquals

/** A flowchart the chat describes, laid out by the code: rows by the arrows, shapes by the words. */
class ChartLayoutTest {
    private val chart = ChartLayout.of(
        listOf(ORDER, PAID, SEND, REMIND),
        listOf(
            ChartArrow(ORDER, PAID),
            ChartArrow(PAID, SEND, "sí"),
            ChartArrow(PAID, REMIND, "no"),
            ChartArrow(REMIND, PAID)
        )
    )

    @Test
    fun `each box is a row below the boxes its arrows come from, a loop back moving nothing`() {
        val rows = chart.nodes.map { node ->
            chart
                .nodes
                .map { it.y }
                .distinct()
                .sorted()
                .indexOf(node.y)
        }

        assertEquals(
            listOf(0, 1, 2, 2),
            rows
        )
    }

    @Test
    fun `a box is under the box its arrow comes from, its children side by side, and no two boxes overlap`() {
        val tree = ChartLayout.of(
            listOf("Animales", "Mamíferos", "Aves", "Perro", "Gato", "Águila"),
            listOf(
                ChartArrow("Animales", "Mamíferos"),
                ChartArrow("Animales", "Aves"),
                ChartArrow("Mamíferos", "Perro"),
                ChartArrow("Mamíferos", "Gato"),
                ChartArrow("Aves", "Águila")
            )
        )

        val middles = tree.nodes.associate {
            it.text to it.x + it.width / 2
        }

        assertEquals(
            listOf(true, true, true),
            listOf(
                middles.getValue("Mamíferos") == (middles.getValue("Perro") + middles.getValue("Gato")) / 2,
                middles.getValue("Aves") == middles.getValue("Águila"),
                !overlaps(tree)
            )
        )
    }

    @Test
    fun `a tree too wide to read downwards goes left to right, long words wrapped in taller boxes, none overlapping`() {
        val leaves = (1..6).map { "Una variación hereditaria bastante larga número $it" }

        val wide = ChartLayout.of(
            listOf("Selección natural") + leaves,
            leaves.map { ChartArrow("Selección natural", it) }
        )

        val root = wide.nodes.first()
        val leafBoxes = wide.nodes.drop(1)

        assertEquals(
            listOf(true, true, true, false),
            listOf(
                leafBoxes.all {
                    it.x > root.x + root.width
                },
                leafBoxes.map { it.x }.distinct().size == 1,
                leafBoxes.all { it.height > root.height },
                overlaps(wide)
            )
        )
    }

    private fun overlaps(chart: Chart): Boolean = chart.nodes.any { one ->
        chart.nodes.any { other ->
            one != other &&
                one.x < other.x + other.width &&
                other.x < one.x + one.width &&
                one.y < other.y + other.height &&
                other.y < one.y + one.height
        }
    }

    @Test
    fun `a question is a decision, the first box and a box no arrow leaves are ends`() {
        val shapes = chart.nodes.map { it.shape }
        val expected = listOf(ROUNDED, DIAMOND, ROUNDED, BOX)
        assertEquals(expected, shapes)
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

        assertEquals(expected, arrows)
    }

    private companion object {
        const val ORDER = "Pedido"
        const val PAID = "¿Pagó?"
        const val SEND = "Enviar"
        const val REMIND = "Recordar el pago"
    }
}
