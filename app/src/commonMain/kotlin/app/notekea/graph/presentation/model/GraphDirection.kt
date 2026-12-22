package app.notekea.graph.presentation.model

/** An arrow key on the graph, as a step on the map. */
enum class GraphDirection(
    val dx: Int,
    val dy: Int
) {
    LEFT(
        -1,
        0
    ),
    RIGHT(1, 0),
    UP(
        0,
        -1
    ),
    DOWN(0, 1)
}
