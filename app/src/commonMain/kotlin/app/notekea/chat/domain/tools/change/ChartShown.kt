package app.notekea.chat.domain.tools.change

/** What a chart added holds, told to the model by its size: as many steps as the script names, or groups and ideas. */
internal object ChartShown {
    private val ARROW = Regex(pattern = "-+>|→")
    private val HEADING = Regex(pattern = "^\\s*(?:(?:[-*•]|\\d+[.)])\\s+)?#{1,6}\\s+\\S")

    fun of(script: String): String {
        val lines = script.lines().filter { it.isNotBlank() }
        val arrows = lines.sumOf { ARROW.findAll(input = it).count() }

        // Ideas grouped by kind have headings and no arrow, as the charts' script reads them (`ChartScript`).
        val headings = lines.count { HEADING.containsMatchIn(input = it) }
        val isGrouped = arrows == 0 && headings >= 2
        if (isGrouped) return "$headings groups and ${lines.size - headings} ideas"

        // A chain on one line ("Mix -> Rest -> Cook") is as many steps as it names, each once.
        val steps = lines
            .flatMap { it.split(regex = ARROW) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        return "${steps.size} steps and $arrows arrows"
    }
}
