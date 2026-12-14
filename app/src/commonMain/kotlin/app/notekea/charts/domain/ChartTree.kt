package app.notekea.charts.domain

/**
 * The boxes of a chart the chat writes as a tree, for [ChartLayout]: an arrow back to a box above (a loop) is left out,
 * each box's [depth] is one more than the deepest box an arrow comes to it from, and its [children] are the boxes one
 * deeper its arrows reach first. [roots] are the boxes no arrow comes to, in the order they were named; [back], the
 * arrows that go back up.
 */
internal class ChartTree private constructor(
    val roots: List<String>,
    val children: Map<String, List<String>>,
    val depth: Map<String, Int>,
    val back: Set<ChartArrow>
) {
    /** The most boxes at one depth. */
    val widest: Int = depth.values.groupingBy { it }.eachCount().values.maxOrNull() ?: 0

    companion object {
        fun of(names: List<String>, arrows: List<ChartArrow>): ChartTree {
            val forward = forwardOf(names = names, arrows = arrows)
            val depth = mutableMapOf<String, Int>()

            orderOf(names = names, arrows = forward).forEach { name ->
                depth[name] = forward.filter { it.to == name }.maxOfOrNull {
                    depth.getValue(it.from) + 1
                } ?: 0
            }

            val parent = names.associateWith { name ->
                forward.firstOrNull {
                    it.to == name && depth.getValue(it.from) + 1 == depth.getValue(name)
                }?.from
            }

            return ChartTree(
                roots = names.filter {
                    parent[it] == null
                },
                children = names.associateWith { name ->
                    names.filter {
                        parent[it] == name
                    }
                },
                depth = depth,
                back = (arrows - forward.toSet()).toSet()
            )
        }

        // The arrows that do not go back to a box on the way to them, found from the first boxes no arrow comes to.
        private fun forwardOf(names: List<String>, arrows: List<ChartArrow>): List<ChartArrow> {
            val reached = arrows
                .filter { it.from != it.to }
                .map { it.to }
                .toSet()

            val starts = names.filter {
                it !in reached
            } + names

            val seen = mutableSetOf<String>()
            val back = mutableSetOf<ChartArrow>()

            fun visit(name: String, path: Set<String>) {
                seen += name

                arrows.filter { it.from == name }.forEach { arrow ->
                    when (arrow.to) {
                        in path, name -> {
                            back += arrow
                        }

                        !in seen -> {
                            visit(
                                name = arrow.to,
                                path = path + arrow.to
                            )
                        }
                    }
                }
            }

            starts.forEach {
                if (it !in seen) visit(name = it, path = setOf(it))
            }

            return arrows.filterNot {
                it in back || it.from == it.to
            }
        }

        // The boxes, each after every box an arrow comes to it from.
        private fun orderOf(names: List<String>, arrows: List<ChartArrow>): List<String> {
            val placed = linkedSetOf<String>()

            while (placed.size < names.size) {
                names.first { name ->
                    name !in placed && arrows.none { it.to == name && it.from !in placed }
                }.let { placed += it }
            }

            return placed.toList()
        }
    }
}
