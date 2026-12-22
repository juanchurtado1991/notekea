package app.notekea.charts.data

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdge
import app.notekea.charts.domain.ChartNode
import app.notekea.charts.domain.ChartNodeKind
import app.notekea.charts.domain.ChartShape
import com.ghost.serialization.Ghost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A chart as its `.canvas` file holds it: written and read back the same, and an Obsidian canvas kept whole. */
class GhostChartCodecTest {
    private val codec = GhostChartCodec()

    @Test
    fun `a chart written is read back as it was, accents and quotes included`() {
        val start = box("a", START, ChartShape.ROUNDED)
        val paid = box("b", PAID)
        val arrow = ChartEdge("e", "a", "b", "sí")

        val chart = Chart(
            listOf(start, paid),
            listOf(arrow)
        )

        val written = codec.write(chart)
        val read = codec.read(written)
        assertEquals(chart, read)
    }

    @Test
    fun `every shape a box can be given is read back as it was written`() {
        val chart = Chart(
            ChartShape.entries.map { box(it.written, it.name, it) },
            emptyList()
        )

        val read = codec.read(codec.write(chart))
        assertEquals(chart, read)
    }

    @Test
    fun `an Obsidian canvas keeps its nodes and arrows as written, an unknown kind and a plain line too`() {
        val chart = codec.read(OBSIDIAN)
        val kinds = chart?.nodes?.map { "${it.kind} ${it.text}" }
        val expected = listOf("FILE Notes/Plan.md", "GROUP Ideas", "TEXT ")
        val written = chart?.let { codec.write(it) }.orEmpty()
        val read = codec.read(written)

        val kept = KEPT.filter {
            it in written
        }

        assertEquals(expected, kinds)
        assertEquals(chart, read)
        assertEquals(KEPT, kept)
    }

    // The code review of 2026-12-11: a node of an unknown kind lost its file, address and label on any save.
    @Test
    fun `a node of an unknown kind keeps its file, address and label after its text is edited`() {
        val json = """{"nodes":[{"id":"w","type":"widget","text":"Old","file":"a.md",""" +
            """"url":"https://notekea.app","label":"Board","x":0,"y":0,"width":10,"height":10}],"edges":[]}"""

        val chart = codec.read(json)
        val edited = chart?.copy(chart.nodes.map { it.copy(text = "New") })
        val written = edited?.let { codec.write(it) }.orEmpty()
        val node = Ghost.deserialize<CanvasDto>(written.encodeToByteArray()).nodes.single()

        assertEquals(
            listOf("widget", "New", "a.md", "https://notekea.app", "Board"),
            listOf(node.type, node.text, node.file, node.url, node.label)
        )
    }

    @Test
    fun `an empty file is an empty chart, and text that is no canvas is none`() {
        val empty = codec.read("")
        assertEquals(Chart.EMPTY, empty)
        assertNull(codec.read("not json"))
    }

    private fun box(id: String, text: String, shape: ChartShape = ChartShape.BOX) =
        ChartNode(id, text, 0, 0, 160, 60, shape)

    private companion object {
        val KEPT = listOf("\"type\":\"widget\"", "\"toEnd\":\"none\"", "\"backgroundStyle\":\"cover\"")
        const val START = "Inicio \"rápido\""
        const val PAID = "¿Pagó?"

        const val OBSIDIAN = """{"nodes":[""" +
            """{"id":"f","type":"file","file":"Notes/Plan.md","x":-10,"y":5,"width":400,"height":300},""" +
            """{"id":"g","type":"group","label":"Ideas","x":0,"y":0,"width":800,"height":600,"color":"4",""" +
            """"background":"Pics/sky.png","backgroundStyle":"cover"},""" +
            """{"id":"w","type":"widget","x":0,"y":0,"width":10,"height":10}""" +
            """],"edges":[{"id":"e","fromNode":"f","fromSide":"right","toNode":"g","toSide":"left",""" +
            """"toEnd":"none","color":"2"}]}"""
    }
}
