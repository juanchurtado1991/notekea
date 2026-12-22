package app.notekea.core.memory.domain

import app.notekea.core.domain.markdown.LineMarks

/**
 * Lines put into or taken out of the memory note. What a line says of a name or a site replaces what was said of it
 * before, so two lines never disagree; the others on the older line stay.
 */
object MemoryEdit {
    const val TITLE = "# Memory"

    /** [note] with [line] under [section]'s heading, made when missing, its [origin] a hidden comment. */
    fun remembered(note: String, line: String, section: MemorySection, origin: String): String {
        val written = "- ${line.trim()} <!-- $origin -->"

        val lines = note.ifBlank { "$TITLE\n" }.trimEnd().lines()

        val sections = MemoryNote.sectionsOf(lines)

        val cleared = lines.mapIndexed { index, old ->
            if (sections[index] == section) without(old, line, section) else old
        }

        val clash = lines.indices.firstOrNull { cleared[it] != lines[it] }

        if (clash != null) {
            return (cleared.take(clash + 1) + written + cleared.drop(clash + 1)).filterNotNull().joined()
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
        val old = fieldLine(note, section, prefix)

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
    fun fieldOf(note: String, section: MemorySection, prefix: String): String = fieldLine(note, section, prefix)
        ?.text
        ?.removePrefix(prefix = prefix)
        .orEmpty()

    private fun fieldLine(note: String, section: MemorySection, prefix: String): MemoryLine? = MemoryNote
        .linesOf(text = note)
        .firstOrNull {
            it.section == section && it.text.startsWith(prefix)
        }

    /** [note] without the line whose text is [line], ignoring its origin, in any section or only in [section]. */
    fun forgotten(note: String, line: String, section: MemorySection? = null): String {
        val lines = note.lines()
        val sections = MemoryNote.sectionsOf(lines)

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

    // [old] without what [new] says again: its names in People and names, its site in Sources; null when it says
    // nothing else.
    private fun without(old: String, new: String, section: MemorySection): String? {
        val text = textOf(old) ?: return old

        val kept = when (section) {
            MemorySection.PEOPLE -> {
                lineOf(text).without(lineOf(new).names.map { it.said.lowercase() }.toSet())
            }

            MemorySection.SOURCES -> {
                val site = SiteLine.namedIn(new).firstOrNull() ?: return old
                SiteLine.without(text, site)
            }

            else -> {
                text
            }
        }

        return kept?.let { old.replaceFirst(text, it) }
    }

    private fun lineOf(text: String): MemoryLine = MemoryLine(MemorySection.PEOPLE, text, null)

    private fun textOf(written: String): String? = LineMarks
        .of(written.trim())
        .bulletText
        ?.replace(regex = MemoryNote.ORIGIN, replacement = "")
        ?.trim()

    private fun List<String>.joined(): String = joinToString(separator = "\n") + "\n"
}
