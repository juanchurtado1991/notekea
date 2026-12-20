package app.notekea.chat.domain.tools.change

import app.notekea.core.domain.markdown.LineMarks

/** What a chart added holds, told to the model by its size: as many steps as the script names, or groups and ideas. */
internal object ChartShown {
    private val ARROW = Regex(pattern = "-+>|→")

    fun of(script: String): String {
        val lines = script.lines().filter { it.isNotBlank() }
        val arrows = lines.sumOf { ARROW.findAll(input = it).count() }

        // Ideas grouped by kind have headings and no arrow, as the charts' script reads them (`ChartScript`).
        val headings = lines.count(::isHeading)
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

    // A heading with a title, also after a list's marker or the bullet the chat writes: "- ## Kinds", "• ## Kinds".
    private fun isHeading(line: String): Boolean {
        val marks = LineMarks.of(line = line)

        val rest = if (marks.isListItem) {
            marks.text
        } else {
            line.replace(regex = PLAIN_BULLET, replacement = "")
        }

        val heading = LineMarks.of(line = rest)
        return heading.isHeading && heading.headingTitle.isNotEmpty()
    }

    private val PLAIN_BULLET = Regex(pattern = "^\\s*•\\s+")
}
