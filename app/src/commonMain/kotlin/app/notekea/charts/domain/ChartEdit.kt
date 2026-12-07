package app.notekea.charts.domain

/** A change made to a chart in its editor; [ChartEdits] makes it. */
sealed interface ChartEdit {
    /** A box of [shape] added with its middle at [x], [y]. */
    data class Add(
        val shape: ChartShape,
        val x: Int,
        val y: Int
    ) : ChartEdit

    /** The box [id] moved so its corner is at [x], [y]. */
    data class Move(
        val id: String,
        val x: Int,
        val y: Int
    ) : ChartEdit

    /** The box [id] says [text]. */
    data class Write(
        val id: String,
        val text: String
    ) : ChartEdit

    /** An arrow from the box [from] to the box [to]. */
    data class Join(
        val from: String,
        val to: String,
        val fromSide: ChartSide? = null,
        val toSide: ChartSide? = null
    ) : ChartEdit

    /** The boxes and arrows [ids] taken out, a box with its arrows. */
    data class Remove(val ids: Set<String>) : ChartEdit

    /** The box [id] made [width] by [height], never smaller than [ChartEdits.MIN_WIDTH] by [ChartEdits.MIN_HEIGHT]. */
    data class Resize(
        val id: String,
        val width: Int,
        val height: Int
    ) : ChartEdit

    /** The boxes [ids] in [color], a JSON Canvas color; none takes it off. */
    data class Paint(
        val ids: Set<String>,
        val color: String?
    ) : ChartEdit

    /** The boxes [ids] drawn as [shape]. */
    data class Reshape(
        val ids: Set<String>,
        val shape: ChartShape
    ) : ChartEdit

    /** The arrow [id] says [text]. */
    data class Label(
        val id: String,
        val text: String
    ) : ChartEdit

    /** Copies of [nodes], and of the arrows of [edges] between them, [dx], [dy] away, each with an id of its own. */
    data class Paste(
        val nodes: List<ChartNode>,
        val edges: List<ChartEdge>,
        val dx: Int,
        val dy: Int
    ) : ChartEdit

    /** The boxes of [moves] moved at once, as a drag of several does at each step. */
    data class MoveAll(val moves: List<Move>) : ChartEdit
}
