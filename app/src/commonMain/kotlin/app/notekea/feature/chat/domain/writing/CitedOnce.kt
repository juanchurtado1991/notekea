package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns

internal object CitedOnce {
    fun of(text: String, cited: List<String>): String {
        val name = cited
            .singleOrNull()
            ?.let { MarkdownPatterns.targetOf(it) }
            ?.takeIf {
                it != cited.single()
            }
            ?: return text

        val fences = FenceTracker()

        val lines = text.lines().map { line ->
            val isCode = fences.read(line)
            val cut = withoutTrailing(line, name)

            val said = LineMarks.of(cut).text
            val isSaid = said.any { it.isLetterOrDigit() } && !said.trimEnd().endsWith(":")
            if (isCode || !isSaid) line else cut
        }

        val isCut = lines != text.lines()
        if (!isCut) return text

        return lines.joinToString(separator = "\n").trimEnd() + "\n\n[[$name]]"
    }

    private fun withoutTrailing(line: String, name: String): String {
        val link = MarkdownPatterns.WIKI_LINK.findAll(line).lastOrNull() ?: return line
        val target = link.groupValues[MarkdownPatterns.TARGET_GROUP]
        val before = line.substring(0, link.range.first)
        val after = line.substring(link.range.last + 1)

        val written = nameKeyOf("/$target")
        val cited = nameKeyOf("/$name")
        val isName = written.endsWith(cited) || cited.endsWith(written)

        val isTrailing =
            link.groupValues[MarkdownPatterns.EMBED_GROUP].isEmpty() &&
                isName &&
                before.lastOrNull()?.let { it == ' ' || it == '\t' } == true &&
                ENDING.matches(after)

        return if (isTrailing) before.trimEnd(' ', '\t') + after else line
    }

    private val ENDING = Regex("[.;,]?[ \\t]*")
}
