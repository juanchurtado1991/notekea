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
        val to: String
    ) : ChartEdit

    /** The boxes and arrows [ids] taken out, a box with its arrows. */
    data class Remove(val ids: Set<String>) : ChartEdit
}
