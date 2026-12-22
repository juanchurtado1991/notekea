package app.notekea.core.memory.domain

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.RelativePath

/**
 * `Notekea/Memory.md` read into its lines (`docs/agent-memory.md`): a bullet under a `##` heading is a line, its
 * trailing HTML comment its origin. A line that reads as a permission is left out: the memory holds meanings and
 * preferences, never leave to act (layer 6).
 */
object MemoryNote {
    /** Notekea's own folder in a vault: the memory, the vault's instructions and the person's skills. */
    val FOLDER = RelativePath("notekea")

    /** Where the memory is kept: beside the vault's instructions, in Notekea's own folder. */
    val PATH = RelativePath("notekea/Memory.md")

    /** Whether [path] is in Notekea's own folder: the chat's, never one of the person's notes to work on. */
    fun isOwn(path: RelativePath): Boolean = path.value.startsWith(
        "${FOLDER.value}/",
        true
    )

    /** Whether [path] is the memory, in a vault's "Notekea" too, as it was named before 2026-12-14. */
    fun isMemory(path: RelativePath): Boolean = path.value.equals(
        PATH.value,
        true
    )

    fun linesOf(text: String): List<MemoryLine> = text
        .lines()
        .map { it.trim() }
        .fold(
            Read(MemorySection.OTHER, emptyList())
        ) { read, line ->
            val heading = MemorySection.ofHeadingLine(line)

            if (heading != null) {
                read.copy(heading)
            } else {
                val kept = LineMarks
                    .of(line)
                    .bulletText
                    ?.let { lineOf(read.section, it) }

                read.copy(lines = read.lines + listOfNotNull(kept))
            }
        }.lines

    // The section a line falls under, and the lines read so far.
    private data class Read(
        val section: MemorySection,
        val lines: List<MemoryLine>
    )

    /** Whether [text] asks for leave to act rather than saying what something means or how it is liked. */
    fun isPermission(text: String): Boolean = PERMISSION.containsMatchIn(text)

    private fun lineOf(section: MemorySection, written: String): MemoryLine? {
        val origin = ORIGIN.find(written)

        val text = written.replace(ORIGIN, "").trim()

        val isRead = text.isNotEmpty() && !isPermission(text)
        if (!isRead) return null

        return MemoryLine(
            section,
            text,
            origin?.groupValues?.get(1)?.trim()
        )
    }

    private val ORIGIN = Regex("<!--(.*?)-->")

    // Leave to skip the card, a question or a search: what only Settings may grant.
    private val PERMISSION = Regex(
        "without (asking|telling|confirm)|don'?t (ask|confirm|tell)|never ask|no (me )?preguntes|" +
            "sin (preguntar|avisar|confirmar)|nunca preguntes|skip the card|sin la tarjeta|automatically|" +
            "autom[aá]ticamente",
        RegexOption.IGNORE_CASE
    )
}
