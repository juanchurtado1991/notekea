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

    // Suite3 14 (2026-12-15): the recipes' mind map was drawn as a chain, its steps named "-> Arepas".
    @Test
    fun `arrows with nothing before them leave the step written above`() {
        val chart = ChartScript.chartOf(script = "Recipes\n\n-> Arepas\n-> Pancakes")

        assertEquals(
            expected = listOf("Recipes", "Arepas", "Pancakes", "n1>n2", "n1>n3"),
            actual = chart?.nodes?.map { it.text }.orEmpty() +
                chart?.edges?.map { "${it.from}>${it.to}" }.orEmpty()
        )
    }

    @Test
    fun `an arrow with nothing before it leaves what the arrow above it left, and each step its own`() {
        val chart = ChartScript.chartOf(script = "Soups -> Tomato\n-> Lentil\nSalads\n-> Greek")

        assertEquals(
            expected = setOf("Soups>Tomato", "Soups>Lentil", "Salads>Greek"),
            actual = chart
                ?.edges
                .orEmpty()
                .map { edge ->
                    val names = chart?.nodes.orEmpty().associate {
                        it.id to it.text
                    }

                    "${names[edge.from]}>${names[edge.to]}"
                }
                .toSet()
        )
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

    // The charts review: a chain on one line, the longer arrows, and a colon in a step's own words.
    @Test
    fun `a chain of arrows on one line joins each step to the next, the label on the last`() {
        val chart = ChartScript.chartOf(script = "Pedido --> Pago 10:30 → Enviar: listo")
        val boxes = chart?.nodes?.map { it.text }
        val arrows = chart?.edges?.map { "${it.from}>${it.to} ${it.label}" }

        assertEquals(
            expected = listOf("Pedido", "Pago 10:30", "Enviar", "n1>n2 ", "n2>n3 listo"),
            actual = boxes.orEmpty() + arrows.orEmpty()
        )
    }

    // The E4B's charts with arrows (the arrows-first description): an answer before its step inside a chain, and a
    // question that pointed at itself.
    @Test
    fun `an answer before its step inside a chain labels the arrow to it, and a step never points at itself`() {
        val chart = ChartScript.chartOf(
            script = "Llega -> ¿Pagó? -> Pagó: Preparar -> Enviar\n¿Pagó? -> ¿Pagó? -> Recordar: no"
        )

        val byText = chart
            ?.nodes
            ?.associate {
                it.id to it.text
            }
            .orEmpty()

        val arrows = chart?.edges?.map { "${byText[it.from]}>${byText[it.to]} ${it.label}".trim() }

        assertEquals(
            expected = listOf("Llega>¿Pagó?", "¿Pagó?>Preparar Pagó", "Preparar>Enviar", "¿Pagó?>Recordar no"),
            actual = arrows
        )
    }

    // The E4B's hiring chart of the chart probe: the answer after the question, and chains split by ';'.
    @Test
    fun `an answer after its question labels the arrow from it, and chains split by a semicolon`() {
        val chart = ChartScript.chartOf(
            script = "Publicar -> ¿Sirve?: Sí -> Oferta; ¿Sirve?: No -> Publicar"
        )

        val byText = chart
            ?.nodes
            ?.associate {
                it.id to it.text
            }
            .orEmpty()

        val arrows = chart?.edges?.map { "${byText[it.from]}>${byText[it.to]} ${it.label}".trim() }

        assertEquals(
            expected = listOf("Publicar>¿Sirve?", "¿Sirve?>Oferta Sí", "¿Sirve?>Publicar No"),
            actual = arrows
        )
    }

    // The round's review: a step's own colon kept, the shorter side the answer after a question, a self-loop line
    // left out whole, and a step's own semicolon kept.
    @Test
    fun `a colon after a question is an answer, a step's own colon and semicolon stay, a loop alone is no box`() {
        val chart = ChartScript.chartOf(
            script = "Start -> Meeting: 10:00 -> Lunch\nLunch -> Paid? -> yes: Ship\nPaid? -> Paid?: no\n" +
                "Mix flour; add water"
        )

        val byText = chart
            ?.nodes
            ?.associate {
                it.id to it.text
            }
            .orEmpty()

        val arrows = chart?.edges?.map { "${byText[it.from]}>${byText[it.to]} ${it.label}".trim() }

        assertEquals(
            expected = listOf<Any?>(
                listOf("Start>Meeting: 10:00", "Meeting: 10:00>Lunch", "Lunch>Paid?", "Paid?>Ship yes"),
                true
            ),
            actual = listOf(arrows, "Mix flour; add water" in byText.values)
        )
    }
}
