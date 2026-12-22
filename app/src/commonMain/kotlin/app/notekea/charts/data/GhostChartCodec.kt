package app.notekea.charts.data

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartCodec
import app.notekea.charts.domain.ChartEdge
import app.notekea.charts.domain.ChartNode
import app.notekea.charts.domain.ChartNodeKind
import app.notekea.charts.domain.ChartShape
import app.notekea.core.data.jsonOrNull
import com.ghost.serialization.Ghost
import com.ghost.serialization.types.RawJson
import com.ghost.serialization.types.RawJsonKind
import kotlin.math.roundToInt

private typealias JsonObject = Map<String, RawJson>

/**
 * [ChartCodec] over Ghost, member by member: what Notekea does not edit in a canvas, its nodes and its edges is kept as
 * the file has it, a member of another app's included.
 */
class GhostChartCodec : ChartCodec {
    override fun read(json: String): Chart? {
        if (json.isBlank()) return Chart.EMPTY

        return jsonOrNull {
            val canvas = Ghost.deserialize<JsonObject>(json.encodeToByteArray())

            Chart(
                objectsOf(canvas[NODES]).map { nodeOf(it) ?: return null },
                objectsOf(canvas[EDGES]).map { edgeOf(it) ?: return null },
                keptOf(canvas, CANVAS_MEMBERS)
            )
        }
    }

    override fun write(chart: Chart): String = Ghost.serialize<JsonObject>(
        mapOf(
            NODES to rawOf(chart.nodes.map { objectOf(it) }),
            EDGES to rawOf(chart.edges.map { objectOf(it) })
        ) + rawOf(chart.kept)
    )

    private fun nodeOf(node: JsonObject): ChartNode? {
        val type = textOf(node[TYPE])
        val kind = ChartNodeKind.of(type)
        val isKnown = type == null || type == kind.written
        val written = textOf(node[ChartNode.SHAPE])
        val shape = ChartShape.of(written)
        val isShapeKnown = written == null || written == shape.written

        // A kind Notekea does not know is edited as text and stays that kind, and a shape it does not know is drawn as
        // a box and stays that shape; only a text's shape is Notekea's.
        val edited = NODE_MEMBERS + listOfNotNull(
            textMemberOf(kind),
            TYPE.takeIf { isKnown },
            ChartNode.SHAPE.takeIf { kind == ChartNodeKind.TEXT && isShapeKnown }
        )

        return ChartNode(
            textOf(node[ID]) ?: return null,
            textOf(node[textMemberOf(kind)]).orEmpty(),
            numberOf(node[X]),
            numberOf(node[Y]),
            numberOf(node[WIDTH]),
            numberOf(node[HEIGHT]),
            shape,
            kind,
            textOf(node[COLOR]),
            keptOf(node, edited)
        )
    }

    private fun objectOf(node: ChartNode): JsonObject = mapOf(
        ID to rawOf(node.id),
        TYPE to rawOf(node.kind.written),
        X to rawOf(node.x),
        Y to rawOf(node.y),
        WIDTH to rawOf(node.width),
        HEIGHT to rawOf(node.height),
        textMemberOf(node.kind) to rawOf(node.text),
        COLOR to node.color?.let { rawOf(it) },
        ChartNode.SHAPE to node.shape.takeIf { node.kind == ChartNodeKind.TEXT }?.let { rawOf(it.written) }
    ).present() + rawOf(node.kept)

    private fun textMemberOf(kind: ChartNodeKind): String = when (kind) {
        ChartNodeKind.TEXT -> TEXT
        ChartNodeKind.FILE -> FILE
        ChartNodeKind.LINK -> URL
        ChartNodeKind.GROUP -> LABEL
    }

    private fun edgeOf(edge: JsonObject): ChartEdge? = ChartEdge(
        textOf(edge[ID]) ?: return null,
        textOf(edge[FROM_NODE]) ?: return null,
        textOf(edge[TO_NODE]) ?: return null,
        textOf(edge[LABEL]).orEmpty(),
        textOf(edge[FROM_SIDE]),
        textOf(edge[TO_SIDE]),
        keptOf(edge, EDGE_MEMBERS)
    )

    private fun objectOf(edge: ChartEdge): JsonObject = mapOf(
        ID to rawOf(edge.id),
        FROM_NODE to rawOf(edge.from),
        TO_NODE to rawOf(edge.to),
        FROM_SIDE to edge.fromSide?.let { rawOf(it) },
        TO_SIDE to edge.toSide?.let { rawOf(it) },
        LABEL to edge.label.ifEmpty { null }?.let { rawOf(it) }
    ).present() + rawOf(edge.kept)

    private fun objectsOf(array: RawJson?): List<JsonObject> = array
        ?.takeUnless { it.isJsonNull }
        ?.let { Ghost.deserialize<List<JsonObject>>(it.bytes) }
        .orEmpty()

    // The members of [json] other than the [edited] ones, each as the JSON text it is.
    private fun keptOf(json: JsonObject, edited: Set<String>): Map<String, String> = (json - edited)
        .mapValues { it.value.decodeToString() }

    // Not RawJson.asStringOrNull: Ghost 1.3.5's garbles the accents of a text that also has an escape.
    private fun textOf(json: RawJson?): String? = json
        ?.takeIf { it.kind() == RawJsonKind.STRING }
        ?.let { Ghost.deserialize<String>(it.bytes) }

    private fun numberOf(json: RawJson?): Int = json?.asDoubleOrNull()?.roundToInt() ?: 0

    private fun rawOf(text: String): RawJson = RawJson.fromString(Ghost.serialize(text))

    private fun rawOf(number: Int): RawJson = RawJson.fromString(number.toString())

    private fun rawOf(objects: List<JsonObject>): RawJson = RawJson.fromString(Ghost.serialize(objects))

    private fun rawOf(kept: Map<String, String>): JsonObject = kept.mapValues { RawJson.fromString(it.value) }

    private fun Map<String, RawJson?>.present(): JsonObject = mapNotNull { (key, value) ->
        value?.let {
            key to it
        }
    }.toMap()

    private companion object {
        const val NODES = "nodes"
        const val EDGES = "edges"
        const val ID = "id"
        const val TYPE = "type"
        const val X = "x"
        const val Y = "y"
        const val WIDTH = "width"
        const val HEIGHT = "height"
        const val TEXT = "text"
        const val FILE = "file"
        const val URL = "url"
        const val LABEL = "label"
        const val COLOR = "color"
        const val FROM_NODE = "fromNode"
        const val TO_NODE = "toNode"
        const val FROM_SIDE = "fromSide"
        const val TO_SIDE = "toSide"
        val CANVAS_MEMBERS = setOf(NODES, EDGES)
        val NODE_MEMBERS = setOf(ID, X, Y, WIDTH, HEIGHT, COLOR)
        val EDGE_MEMBERS = setOf(ID, FROM_NODE, TO_NODE, FROM_SIDE, TO_SIDE, LABEL)
    }
}
