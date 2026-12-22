package app.notekea.graph.presentation.model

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
