package app.notekea.feature.charts.domain

import kotlin.math.ceil
import kotlin.math.max

object ChartLayout {
    const val WIDTH = 200
    const val HEIGHT = 70
    private const val MOST_ACROSS = 4

    private const val LETTER = 8
    private const val LINE = 20
    private const val ROOM_ACROSS = 32
    private const val ROOM_DOWN = 24
    private const val NARROWEST = 140
    private const val WIDEST = 260
    private const val LOWEST = 56
    private const val DECISION_WIDER = 1.4
    private const val DECISION_TALLER = 1.6

    private const val BESIDE_GAP = 40
    private const val DEPTH_GAP = 80
    private const val STACKED_GAP = 20
    private const val COLUMN_GAP = 110

    fun of(steps: List<String>, arrows: List<ChartArrow>): Chart {
        val trimmed = arrows.map { ChartArrow(it.from.trim(), it.to.trim(), it.label.trim()) }
        val ends = trimmed.flatMap { listOf(it.from, it.to) }
        val names = (steps.map { it.trim() } + ends).distinct()
        val tree = ChartTree.of(names, trimmed)
        val isAcross = tree.widest > MOST_ACROSS

        val boxes = names.associateWith { name ->
            sizeOf(name, shapeOf(name, names, trimmed))
        }

        val places = Places(tree, boxes, isAcross).all()

        val nodes = names.map { name ->
            val box = boxes.getValue(name)
            val place = places.getValue(name)

            ChartNode(
                idOf(name, names),
                name,
                place.first,
                place.second,
                box.width,
                box.height,
                box.shape
            )
        }

        val aside = if (isAcross) ChartSide.BOTTOM.written else ChartSide.RIGHT.written

        val edges = trimmed.mapIndexed { index, arrow ->
            val skipped = tree.depth.getValue(arrow.to) - tree.depth.getValue(arrow.from)
            val isBack = arrow in tree.back || skipped > 1

            ChartEdge(
                "e${index + 1}",
                idOf(arrow.from, names),
                idOf(arrow.to, names),
                arrow.label,
                aside.takeIf { isBack },
                aside.takeIf { isBack }
            )
        }

        return Chart(nodes, edges)
    }

    private fun sizeOf(name: String, shape: ChartShape): Box {
        val letters = name.length * LETTER

        val width = (letters + ROOM_ACROSS).coerceIn(NARROWEST, WIDEST)

        val lines = max(1, ceil(letters.toDouble() / (width - ROOM_ACROSS)).toInt())
        val height = max(LOWEST, lines * LINE + ROOM_DOWN)
        if (shape != ChartShape.DIAMOND) return Box(width, height, shape)
        return Box((width * DECISION_WIDER).toInt(), (height * DECISION_TALLER).toInt(), shape)
    }

    private fun shapeOf(name: String, names: List<String>, arrows: List<ChartArrow>): ChartShape {
        val isLast = arrows.isNotEmpty() && arrows.none { it.from == name }
        val isEnd = name == names.first() || isLast

        return when {
            name.endsWith("?") -> ChartShape.DIAMOND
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
                place(root, start)
                start += spanOf(name = root) + gap * 2
            }

            val depths = tree.depth.values
                .distinct()
                .sorted()

            val deep = depths.associateWith { depth ->
                tree
                    .depth
                    .filterValues { it == depth }
                    .keys
                    .maxOf(::deepOf)
            }

            val offsets = depths.runningFold(0) { offset, depth ->
                offset + deep.getValue(depth) + if (isAcross) COLUMN_GAP else DEPTH_GAP
            }

            return boxes.mapValues { (name, box) ->
                val depth = tree.depth.getValue(name)

                val along = offsets[depths.indexOf(depth)] + (deep.getValue(depth) - deepOf(name)) / 2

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
                place(kid, next)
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
