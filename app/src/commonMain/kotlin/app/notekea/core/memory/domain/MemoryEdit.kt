package app.notekea.core.memory.domain

import app.notekea.core.domain.markdown.LineMarks

/**
 * Lines put into or taken out of the memory note. A line that says what a name means replaces the one before, so two
 * lines never disagree.
 */
object MemoryEdit {
    const val TITLE = "# Memory"

    /** [note] with [line] under [section]'s heading, made when missing, its [origin] a hidden comment. */
    fun remembered(note: String, line: String, section: MemorySection, origin: String): String {
        val written = "- ${line.trim()} <!-- $origin -->"

        val lines = note.ifBlank { "$TITLE\n" }.trimEnd().lines()

        val clash = clashOf(lines, line, section)

        if (clash != null) {
            return replacing(lines, clash, written)
        }

        val heading = lines.indexOfFirst {
            MemorySection.ofHeadingLine(line = it) == section
        }

        if (heading < 0) return (lines + "" + "## ${section.heading}" + written).joined()

        val end = (heading + 1 until lines.size).firstOrNull {
            LineMarks.of(lines[it].trim()).isHeading
        }
            ?: lines.size

        val last = (heading + 1 until end).lastOrNull { lines[it].isNotBlank() } ?: heading

        return (lines.take(n = last + 1) + written + lines.drop(last + 1)).joined()
    }

    /** [note] with the line of [section] starting with [prefix] set to [value], or removed when [value] is blank. */
    fun withField(
        note: String,
        section: MemorySection,
        prefix: String,
        value: String,
        origin: String
    ): String {
        val old = MemoryNote
            .linesOf(text = note)
            .firstOrNull {
                it.section == section && it.text.startsWith(prefix)
            }

        // Only [section]'s line is cleared: the same words kept under another heading stay.
        val cleared = old?.let { forgotten(note, it.text, section) } ?: note

        if (value.isBlank()) return cleared

        return remembered(
            cleared,
            prefix + value.trim(),
            section,
            origin
        )
    }

    /** Empty when there is none. */
    fun fieldOf(note: String, section: MemorySection, prefix: String): String = MemoryNote
        .linesOf(text = note)
        .firstOrNull {
            it.section == section && it.text.startsWith(prefix)
        }?.text
        ?.removePrefix(prefix = prefix)
        .orEmpty()

    /** [note] without the line whose text is [line], ignoring its origin, in any section or only in [section]. */
    fun forgotten(note: String, line: String, section: MemorySection? = null): String {
        val lines = note.lines()
        val sections = sectionsOf(lines)

        val kept = lines.filterIndexed { index, written ->
            val isInSection = section == null || sections[index] == section

            val isLine = textOf(written = written)?.equals(
                other = line.trim(),
                ignoreCase = true
            ) == true

            !isInSection || !isLine
        }

        return if (kept.size == lines.size) note else kept.joined()
    }

    /**
     * The index of the line of [section] that [new] says again, or null; only a line under the same heading can clash.
     */
    private fun clashOf(lines: List<String>, new: String, section: MemorySection): Int? {
        val sections = sectionsOf(lines)

        return lines.indices.firstOrNull {
            sections[it] == section && isClash(lines[it], new, section)
        }
    }

    private fun sectionsOf(lines: List<String>): List<MemorySection> = lines
        .runningFold(initial = MemorySection.OTHER) { current, written ->
            MemorySection.ofHeadingLine(written) ?: current
        }.drop(1)

    // A name said again in People and names, whichever of a line's names it is, or the same site again in Sources.
    private fun isClash(old: String, new: String, section: MemorySection): Boolean {
        val text = textOf(old) ?: return false

        return when (section) {
            MemorySection.PEOPLE -> {
                val before = namesOf(text)
                val after = namesOf(new)

                before.any {
                    it in after
                }
            }

            MemorySection.SOURCES -> {
                val before = DOMAIN.find(text)?.value
                val after = DOMAIN.find(new)?.value
                before != null && before.equals(after, true)
            }

            else -> {
                false
            }
        }
    }

    private fun namesOf(text: String): Set<String> = MemoryLine(
        section = MemorySection.PEOPLE,
        text = text,
        origin = null
    ).names
        .map { it.said.lowercase() }
        .toSet()

    private fun textOf(written: String): String? = LineMarks
        .of(written.trim())
        .bulletText
        ?.replace(regex = ORIGIN, replacement = "")
        ?.trim()

    private fun replacing(
        lines: List<String>,
        at: Int,
        written: String
    ): String = (lines.take(n = at) + written + lines.drop(at + 1)).joined()

    private fun List<String>.joined(): String = joinToString(separator = "\n") + "\n"

    private val ORIGIN = Regex("<!--(.*?)-->")
    private val DOMAIN = Regex(
        "[a-z0-9*][a-z0-9.-]*\\.[a-z]{2,}",
        RegexOption.IGNORE_CASE
    )
}
