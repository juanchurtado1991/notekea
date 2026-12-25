package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.domain.time.CalendarDate

/**
 * What must end its line to be read: a block id, a date of the Tasks plugin's (`📅 2026-12-30`), and the pipe that
 * closes a table's row. A link goes before it, never after.
 */
internal object LineEnding {
    private const val DATE = "[📅⏳🛫✅➕❌]\\uFE0F?[ \\t]*${CalendarDate.ISO_PATTERN}"
    private const val BLOCK_ID = "\\^[\\w-]+"

    // One or more in a row, or none, each with the space before it.
    private val AT_END = Regex("(?:[ \\t]+(?:$DATE|$BLOCK_ID))*$")

    /** [line] with [link] in it, before what must end it. */
    fun linked(line: String, link: String): String {
        val end = startOf(line)
        return line.take(end) + link + line.drop(end)
    }

    // Where what must end [line] starts, the space before it too: its end when nothing must.
    private fun startOf(line: String): Int {
        val pipe = TableRow.closingPipeOf(line)
        if (pipe != null) return line.take(pipe).trimEnd().length
        return AT_END.find(line)?.range?.first ?: line.length
    }
}
