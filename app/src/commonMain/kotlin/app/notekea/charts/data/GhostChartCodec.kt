package app.notekea.charts.data

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartEdge
import app.notekea.charts.domain.ChartNode
import app.notekea.charts.domain.ChartNodeKind
import app.notekea.charts.domain.ChartShape
import com.ghost.serialization.Ghost
import com.ghost.serialization.exception.GhostJsonException

/**
 * [ChartCodec] over Ghost: a node of another kind than text keeps its file, address or label as it was, and so does one
 * of a kind Notekea does not know, edited as text.
 */
class GhostChartCodec : ChartCodec {
    override fun read(json: String): Chart? {
        if (json.isBlank()) return Chart.EMPTY

        val canvas = try {
            Ghost.deserialize<CanvasDto>(json.encodeToByteArray())
        } catch (_: GhostJsonException) {
            return null
        }

        return Chart(
            nodes = canvas.nodes.map { nodeOf(dto = it) },
            edges = canvas.edges.map { edgeOf(dto = it) }
        )
    }

    override fun write(chart: Chart): String = Ghost.serialize(
        value = CanvasDto(
            nodes = chart.nodes.map { dtoOf(node = it) },
            edges = chart.edges.map { dtoOf(edge = it) }
        )
    )

    private fun nodeOf(dto: CanvasNodeDto): ChartNode {
        val kind = ChartNodeKind.of(written = dto.type)

        val text = when (kind) {
            ChartNodeKind.TEXT -> dto.text
            ChartNodeKind.FILE -> dto.file
            ChartNodeKind.LINK -> dto.url
            ChartNodeKind.GROUP -> dto.label
        }

        // What the node writes besides its own text: a node of an unknown kind, read as text, lost its file, address
        // and label on the next save (code review of 2026-12-11).
        val kept = mapOf(
            TYPE to dto.type.takeIf { it != kind.written },
            TEXT to dto.text.takeIf { kind != ChartNodeKind.TEXT },
            FILE to dto.file.takeIf { kind != ChartNodeKind.FILE },
            URL to dto.url.takeIf { kind != ChartNodeKind.LINK },
            LABEL to dto.label.takeIf { kind != ChartNodeKind.GROUP },
            SUBPATH to dto.subpath,
            BACKGROUND to dto.background,
            BACKGROUND_STYLE to dto.backgroundStyle
        )

        return ChartNode(
            id = dto.id,
            text = text.orEmpty(),
            x = dto.x,
            y = dto.y,
            width = dto.width,
            height = dto.height,
            shape = ChartShape.of(written = dto.shape),
            kind = kind,
            color = dto.color,
            kept = kept.present()
        )
    }

    private fun dtoOf(node: ChartNode): CanvasNodeDto = CanvasNodeDto(
        id = node.id,
        type = node.kept[TYPE] ?: node.kind.written,
        x = node.x,
        y = node.y,
        width = node.width,
        height = node.height,
        text = node.text.takeIf { node.kind == ChartNodeKind.TEXT } ?: node.kept[TEXT],
        file = node.text.takeIf { node.kind == ChartNodeKind.FILE } ?: node.kept[FILE],
        url = node.text.takeIf { node.kind == ChartNodeKind.LINK } ?: node.kept[URL],
        label = node.text.takeIf { node.kind == ChartNodeKind.GROUP } ?: node.kept[LABEL],
        color = node.color,
        shape = node.shape.takeIf { node.kind == ChartNodeKind.TEXT }?.written,
        subpath = node.kept[SUBPATH],
        background = node.kept[BACKGROUND],
        backgroundStyle = node.kept[BACKGROUND_STYLE]
    )

    private fun edgeOf(dto: CanvasEdgeDto): ChartEdge = ChartEdge(
        id = dto.id,
        from = dto.fromNode,
        to = dto.toNode,
        label = dto.label.orEmpty(),
        fromSide = dto.fromSide,
        toSide = dto.toSide,
        kept = mapOf(TO_END to dto.toEnd, FROM_END to dto.fromEnd, COLOR to dto.color).present()
    )

    // JSON Canvas draws a head at an arrow's end unless the file says otherwise: the ends are kept as they were.
    private fun dtoOf(edge: ChartEdge): CanvasEdgeDto = CanvasEdgeDto(
        id = edge.id,
        fromNode = edge.from,
        toNode = edge.to,
        fromSide = edge.fromSide,
        toSide = edge.toSide,
        toEnd = edge.kept[TO_END],
        fromEnd = edge.kept[FROM_END],
        color = edge.kept[COLOR],
        label = edge.label.ifEmpty { null }
    )

    private fun Map<String, String?>.present(): Map<String, String> = mapNotNull { (key, value) ->
        value?.let {
            key to it
        }
    }.toMap()

    private companion object {
        const val TYPE = "type"
        const val TEXT = "text"
        const val FILE = "file"
        const val URL = "url"
        const val LABEL = "label"
        const val SUBPATH = "subpath"
        const val BACKGROUND = "background"
        const val BACKGROUND_STYLE = "backgroundStyle"
        const val TO_END = "toEnd"
        const val FROM_END = "fromEnd"
        const val COLOR = "color"
    }
}
