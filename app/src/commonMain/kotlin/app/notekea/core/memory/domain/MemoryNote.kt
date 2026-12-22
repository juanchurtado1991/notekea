package app.notekea.core.memory.domain

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.RelativePath

/**
 * The memory note read into lines: a bullet under a `##` heading, its trailing HTML comment the origin. A line grants
 * no leave to act, whatever it says: only Settings does, read by the code.
 */
object MemoryNote {
    /** Notekea's own folder in a vault: the memory, the vault's instructions and the person's skills. */
    val FOLDER = RelativePath("notekea")

    val PATH = RelativePath("notekea/Memory.md")

    /** Whether [path] is in Notekea's own folder, never a note of the person's to work on. */
    fun isOwn(path: RelativePath): Boolean = path.value.startsWith(
        "${FOLDER.value}/",
        true
    )

    /** Whether [path] is the memory, in any case, so one in an older "Notekea" folder counts too. */
    fun isMemory(path: RelativePath): Boolean = path.value.equals(
        PATH.value,
        true
    )

    fun linesOf(text: String): List<MemoryLine> {
        val lines = text.lines().map { it.trim() }

        return sectionsOf(lines).zip(lines).mapNotNull { (section, line) ->
            if (MemorySection.ofHeadingLine(line) != null) return@mapNotNull null

            LineMarks
                .of(line)
                .bulletText
                ?.let { lineOf(section, it) }
        }
    }

    /** The section each of [lines] falls under; a heading's own line is its section. */
    internal fun sectionsOf(lines: List<String>): List<MemorySection> = lines
        .runningFold(initial = MemorySection.OTHER) { current, written ->
            MemorySection.ofHeadingLine(written) ?: current
        }.drop(1)

    private fun lineOf(section: MemorySection, written: String): MemoryLine? {
        val origin = ORIGIN.find(written)

        val text = written.replace(ORIGIN, "").trim()

        if (text.isEmpty()) return null

        return MemoryLine(
            section,
            text,
            origin?.groupValues?.get(1)?.trim()
        )
    }

    /** A line's hidden origin comment, its text in group 1. */
    internal val ORIGIN = Regex("<!--(.*?)-->")
}
