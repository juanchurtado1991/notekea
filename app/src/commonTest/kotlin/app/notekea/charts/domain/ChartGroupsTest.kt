package app.notekea.charts.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * "Creame un gráfico del CV con su FODA" (dogfood 2026-12-07) drew a flowchart of boxes shared by three branches: ideas
 * by kind are a heading each with its ideas under it, laid out as a grid of coloured groups, two to a row.
 */
class ChartGroupsTest {
    private val swot = """
        ## Fortalezas
        - 5 años en logística
        - Inglés avanzado
        ## Debilidades
        - Sin título universitario
        ## Oportunidades
        - Cursos gratuitos
        ## Amenazas
        - Mucha competencia
    """.trimIndent()

    @Test
    fun `ideas under headings are groups two to a row, each its colour, its ideas boxes inside it`() {
        val chart = ChartScript.chartOf(script = swot)
        val groups = chart?.nodes.orEmpty().filter { it.kind == ChartNodeKind.GROUP }

        val inside = chart
            ?.nodes
            .orEmpty()
            .filter { it.kind != ChartNodeKind.GROUP }
            .map { box ->
                val group = groups.single {
                    box.x in it.x..(it.x + it.width) && box.y in it.y..(it.y + it.height)
                }

                "${group.text}: ${box.text} ${box.color}"
            }

        assertEquals(
            expected = listOf(
                "Fortalezas 4 0 0",
                "Debilidades 1 400 0",
                "Oportunidades 5 0",
                "Amenazas 2 400"
            ) to listOf(
                "Fortalezas: 5 años en logística 4",
                "Fortalezas: Inglés avanzado 4",
                "Debilidades: Sin título universitario 1",
                "Oportunidades: Cursos gratuitos 5",
                "Amenazas: Mucha competencia 2"
            ),
            actual = groups.mapIndexed { at, it ->
                if (at < 2) {
                    "${it.text} ${it.color} ${it.x} ${it.y}"
                } else {
                    "${it.text} ${it.color} ${it.x}"
                }
            } to inside
        )
    }

    @Test
    fun `the second row starts below the taller group of the first, and no arrow is drawn`() {
        val chart = ChartScript.chartOf(script = swot)
        val groups = chart?.nodes.orEmpty().filter { it.kind == ChartNodeKind.GROUP }

        val first = groups.take(n = 2).maxOf {
            it.y + it.height
        }

        assertEquals(
            expected = true to emptyList(),
            actual = (groups.drop(n = 2).all { it.y > first }) to chart?.edges
        )
    }

    @Test
    fun `with arrows a heading is no step, and headings with no idea are no chart`() {
        val flow = ChartScript.chartOf(script = "## Pasos\nPedido -> Envío")

        assertEquals(
            expected = listOf("Pedido", "Envío"),
            actual = flow?.nodes?.map { it.text }
        )

        assertNull(actual = ChartScript.chartOf(script = "## Fortalezas\n## Debilidades"))
    }

    @Test
    fun `a title over the kinds and a kind with no idea are no groups, and the colours stay in their order`() {
        val chart = ChartScript.chartOf(script = "# Análisis FODA\nDaniela, 2026\n## Vacío\n$swot")
        val groups = chart?.nodes.orEmpty().filter { it.kind == ChartNodeKind.GROUP }

        assertEquals(
            expected = listOf("Fortalezas 4", "Debilidades 1", "Oportunidades 5", "Amenazas 2"),
            actual = groups.map { "${it.text} ${it.color}" }
        )
    }

    @Test
    fun `a title over plain steps is still a flowchart, and a heading written in a list is one`() {
        val flow = ChartScript.chartOf(script = "## Cómo hacer arepas\nMezclar\nAmasar\nCocinar")
        val listed = ChartScript.chartOf(script = "1. ## Pros\n- Barato\n2. ## Contras\n- Lento\n#")

        assertEquals(
            expected = Triple(
                listOf("Mezclar", "Amasar", "Cocinar"),
                2,
                listOf("Pros", "Barato", "Contras", "Lento")
            ),
            actual = Triple(
                flow?.nodes?.map { it.text },
                flow?.edges?.size,
                listed?.nodes?.map { it.text }
            )
        )
    }
}
