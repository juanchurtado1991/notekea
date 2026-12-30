package app.notekea.feature.charts.domain

sealed interface ChartEdit {
    data class Add(
        val shape: ChartShape,
        val x: Int,
        val y: Int
    ) : ChartEdit

    data class Move(
        val id: String,
        val x: Int,
        val y: Int
    ) : ChartEdit

    data class Write(val id: String, val text: String) : ChartEdit

    /** An arrow from the box [from] to the box [to]. */
    data class Join(
        val from: String,
        val to: String,
        val fromSide: ChartSide? = null,
        val toSide: ChartSide? = null
    ) : ChartEdit

    data class Remove(val ids: Set<String>) : ChartEdit

    data class Resize(
        val id: String,
        val width: Int,
        val height: Int
    ) : ChartEdit

    data class Paint(val ids: Set<String>, val color: String?) : ChartEdit

    data class Reshape(val ids: Set<String>, val shape: ChartShape) : ChartEdit

    data class Label(val id: String, val text: String) : ChartEdit

    data class Paste(
        val nodes: List<ChartNode>,
        val edges: List<ChartEdge>,
        val dx: Int,
        val dy: Int
    ) : ChartEdit

    data class MoveAll(val moves: List<Move>) : ChartEdit
}
