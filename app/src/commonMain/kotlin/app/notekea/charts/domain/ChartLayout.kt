package app.notekea.charts.domain

import kotlin.math.ceil
import kotlin.math.max

/**
 * A flowchart laid out by the code, as the chat writes one (redone on the developer's smoke of 2026-12-14: rows of
 * every box at a depth crossed their arrows over the boxes): a tree ([ChartTree]), each box under the box its arrow
 * comes from, its boxes beside each other, sized to its words so none spills; a tree too wide to read downwards (more
 * than [MOST_ACROSS] boxes at a depth) is laid out left to right. A box's shape comes from its words (a question is a
 * decision; the first and last, ends).
 */
object ChartLayout {
    const val WIDTH = 200
    const val HEIGHT = 70
    private const val MOST_ACROSS = 4

    // Words are measured by an average letter of the chart's text; a box keeps room around them.
    private const val LETTER = 8
    private const val LINE = 20
    private const val ROOM_ACROSS = 32
    private const val ROOM_DOWN = 24
    private const val NARROWEST = 140
    private const val WIDEST = 260
    private const val LOWEST = 56
    private const val DECISION_WIDER = 1.4
    private const val DECISION_TALLER = 1.6

    // Between boxes side by side, and between depths: room for an arrow and its label.
    private const val BESIDE_GAP = 40
    private const val DEPTH_GAP = 80
    private const val STACKED_GAP = 20
    private const val COLUMN_GAP = 110

    /** The chart of the boxes named in [steps], in order, joined by [arrows]. */
    fun of(steps: List<String>, arrows: List<ChartArrow>): Chart {
        val trimmed = arrows.map { ChartArrow(it.from.trim(), it.to.trim(), it.label.trim()) }
        val ends = trimmed.flatMap { listOf(it.from, it.to) }
        val names = (steps.map { it.trim() } + ends).distinct()
        val tree = ChartTree.of(names = names, arrows = trimmed)
        val isAcross = tree.widest > MOST_ACROSS

        val boxes = names.associateWith { name ->
            sizeOf(
                name = name,
                shape = shapeOf(name = name, names = names, arrows = trimmed)
            )
        }

        val places = Places(tree = tree, boxes = boxes, isAcross = isAcross).all()

        val nodes = names.map { name ->
            val box = boxes.getValue(name)
            val place = places.getValue(name)

            ChartNode(
                id = idOf(name = name, names = names),
                text = name,
                x = place.first,
                y = place.second,
                width = box.width,
                height = box.height,
                shape = box.shape
            )
        }

        // An arrow back up goes round by the boxes' outer side, off the arrows down.
        val aside = if (isAcross) ChartSide.BOTTOM.written else ChartSide.RIGHT.written

        val edges = trimmed.mapIndexed { index, arrow ->
            // An arrow that skips a depth would run straight through the boxes between: it goes round them too.
            val isBack =
                arrow in tree.back || tree.depth.getValue(arrow.to) - tree.depth.getValue(arrow.from) > 1

            ChartEdge(
                id = "e${index + 1}",
                from = idOf(name = arrow.from, names = names),
                to = idOf(name = arrow.to, names = names),
                label = arrow.label,
                fromSide = aside.takeIf { isBack },
                toSide = aside.takeIf { isBack }
            )
        }

        return Chart(nodes = nodes, edges = edges)
    }

    // Wide enough for a short name on one line; a long one wraps at the widest, and the box grows down.
    private fun sizeOf(name: String, shape: ChartShape): Box {
        val letters = name.length * LETTER

        val width = (letters + ROOM_ACROSS).coerceIn(
            minimumValue = NARROWEST,
            maximumValue = WIDEST
        )

        val lines = max(1, ceil(letters.toDouble() / (width - ROOM_ACROSS)).toInt())
        val height = max(LOWEST, lines * LINE + ROOM_DOWN)
        if (shape != ChartShape.DIAMOND) return Box(width = width, height = height, shape = shape)
        return Box((width * DECISION_WIDER).toInt(), (height * DECISION_TALLER).toInt(), shape)
    }

    private fun shapeOf(name: String, names: List<String>, arrows: List<ChartArrow>): ChartShape {
        val isLast = arrows.isNotEmpty() && arrows.none { it.from == name }
        val isEnd = name == names.first() || isLast

        return when {
            name.endsWith(suffix = "?") -> ChartShape.DIAMOND
            isEnd -> ChartShape.ROUNDED
            else -> ChartShape.BOX
        }
    }

    private fun idOf(name: String, names: List<String>): String = "n${names.indexOf(name) + 1}"

    private class Box(
        val width: Int,
        val height: Int,
        val shape: ChartShape
    )

    /**
     * Where each box goes: across, a box's subtree takes the room of its boxes side by side and the box is centred
     * over its children; down, each depth takes the room of its tallest (left to right, widest) box.
     */
    private class Places(
        private val tree: ChartTree,
        private val boxes: Map<String, Box>,
        private val isAcross: Boolean
    ) {
        private val gap = if (isAcross) STACKED_GAP else BESIDE_GAP
        private val spans = mutableMapOf<String, Int>()
        private val middles = mutableMapOf<String, Int>()

        fun all(): Map<String, Pair<Int, Int>> {
            var start = 0

            tree.roots.forEach { root ->
                place(name = root, start = start)
                start += spanOf(name = root) + gap * 2
            }

            val depths = tree.depth.values.distinct().sorted()

            val deep = depths.associateWith { depth ->
                tree
                    .depth
                    .filterValues { it == depth }
                    .keys
                    .maxOf(::deepOf)
            }

            val offsets = depths.runningFold(initial = 0) { offset, depth ->
                offset + deep.getValue(depth) + if (isAcross) COLUMN_GAP else DEPTH_GAP
            }

            return boxes.mapValues { (name, box) ->
                val depth = tree.depth.getValue(name)

                val along =
                    offsets[depths.indexOf(depth)] + (deep.getValue(depth) - deepOf(name)) / 2

                val across = middles.getValue(name) - acrossOf(name) / 2
                if (isAcross) along to across else across to along
            }
        }

        private fun place(name: String, start: Int) {
            val middle = start + spanOf(name = name) / 2
            middles[name] = middle
            val kids = tree.children.getValue(name)
            var next = middle - (kids.sumOf(::spanOf) + gap * (kids.size - 1).coerceAtLeast(0)) / 2

            kids.forEach { kid ->
                place(name = kid, start = next)
                next += spanOf(name = kid) + gap
            }
        }

        private fun spanOf(name: String): Int = spans.getOrPut(name) {
            val kids = tree.children.getValue(name)
            max(acrossOf(name), kids.sumOf(::spanOf) + gap * (kids.size - 1).coerceAtLeast(0))
        }

        private fun acrossOf(name: String): Int = boxes.getValue(name).let {
            if (isAcross) {
                it.height
            } else {
                it.width
            }
        }

        private fun deepOf(name: String): Int = boxes.getValue(name).let {
            if (isAcross) {
                it.width
            } else {
                it.height
            }
        }
    }
}
