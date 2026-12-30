package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.markdown.LineMarks

internal object ChartShown {
    private val ARROW = Regex("-+>|→")

    fun of(script: String): String {
        val lines = script.lines().filter { it.isNotBlank() }
        val arrows = lines.sumOf { ARROW.findAll(it).count() }

        val headings = lines.count(::isHeading)
        val isGrouped = arrows == 0 && headings >= 2
        if (isGrouped) return "$headings groups and ${lines.size - headings} ideas"

        val steps = lines
            .flatMap { it.split(ARROW) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        return "${steps.size} steps and $arrows arrows"
    }

    private fun isHeading(line: String): Boolean {
        val marks = LineMarks.of(line)

        val rest = if (marks.isListItem) {
            marks.text
        } else {
            line.replace(PLAIN_BULLET, "")
        }

        val heading = LineMarks.of(rest)
        return heading.isHeading && heading.headingTitle.isNotEmpty()
    }

    private val PLAIN_BULLET = Regex("^\\s*•\\s+")
}
