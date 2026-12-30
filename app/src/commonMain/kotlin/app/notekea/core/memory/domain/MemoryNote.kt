package app.notekea.core.memory.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.LineMarks

/** A memory line never grants permission to act; only Settings does. */
object MemoryNote {
    val FOLDER = RelativePath("notekea")

    val PATH = RelativePath("notekea/Memory.md")

    fun isOwn(path: RelativePath): Boolean = path.value.startsWith("${FOLDER.value}/", true)

    fun isMemory(path: RelativePath): Boolean = path.value.equals(PATH.value, true)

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

    internal val ORIGIN = Regex("<!--(.*?)-->")
}
