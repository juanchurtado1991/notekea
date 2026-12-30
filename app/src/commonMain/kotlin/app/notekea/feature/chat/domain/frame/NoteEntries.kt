package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.text.NoteDocument

internal object NoteEntries {
    fun of(text: String): List<FrameEntry> {
        val written = NoteDocument.fromText(text).body.lines()

        val fenced = fencedIn(written)
        val lines = written.map { it.trim() }

        return lines
            .zip(other = sectionsOf(written))
            .filterIndexed { index, (line, _) ->
                val isRuled = isRule(lines.getOrNull(index + 1).orEmpty())

                !fenced[index] &&
                    isEntry(line) &&
                    !isRuled
            }.map { (line, section) -> FrameEntry(line, section) }
    }

    fun placedIn(body: List<String>): List<FrameEntry> =
        body.zip(sectionsOf(body)) { line, section -> FrameEntry(line.trim(), section) }

    fun writing(lines: List<FrameEntry>): List<FrameEntry> = lines.filterIndexed { at, one ->
        val next = lines.getOrNull(at + 1)?.line.orEmpty()
        val isOverRule = next.isNotEmpty() && isBlankOrRule(next)
        !isBlankOrRule(one.line) && !isOverRule && !LineMarks.of(one.line).isSectionHeading
    }

    fun isBlankOrRule(line: String): Boolean = line.all { it in RULE }

    fun sectionsOf(body: List<String>): List<String> = body
        .zip(other = fencedIn(body))
        .runningFold(initial = emptyList<Pair<Int, String>>()) { above, (line, isFenced) ->
            val marks = LineMarks.of(line.trim())
            val level = marks.headingLevel
            val isHeading = !isFenced && marks.isSectionHeading
            if (isHeading) above.filter { it.first < level } + (level to marks.headingTitle) else above
        }.drop(1)
        .map { above -> above.joinToString(UNDER) { it.second } }

    fun renamed(section: String, old: String, new: String): String = section
        .split(UNDER)
        .map { if (it == old) new else it }
        .filter { it.isNotEmpty() }
        .joinToString(UNDER)

    fun fencedIn(lines: List<String>): List<Boolean> {
        val fences = FenceTracker()
        return lines.map { fences.read(it) }
    }

    private fun isEntry(line: String): Boolean {
        val marks = LineMarks.of(line)
        val isRow = marks.isTableRow && line.any { it !in RULE }
        val isItem = marks.isListItem && marks.text.isNotBlank()
        return marks.quoteDepth == 0 && (isRow || isItem)
    }

    private fun isRule(line: String): Boolean =
        LineMarks.of(line).isTableRow &&
            line.all { it in RULE } &&
            DASH in line

    const val UNDER = " › "

    private const val RULE = "|-: "
    private const val DASH = '-'
}
