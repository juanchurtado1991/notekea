package app.notekea.charts.domain

/**
 * A chart of the vault: boxes ([nodes]) joined by arrows ([edges]), kept as a JSON Canvas file (`.canvas`, the open
 * format Obsidian writes), so the same chart opens in both apps. What else the file writes is kept as it was ([kept],
 * each member's JSON).
 */
data class Chart(
    val nodes: List<ChartNode>,
    val edges: List<ChartEdge>,
    val kept: Map<String, String> = emptyMap()
) {
    fun nodeOf(id: String): ChartNode? = nodes.firstOrNull { it.id == id }

    companion object {
        val EMPTY = Chart(emptyList(), emptyList())
    }
}
