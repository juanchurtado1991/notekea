package app.notekea.chat.domain.writing

import app.notekea.core.domain.time.CalendarDate

/**
 * What must end its line to be read: a block id, and a date of the Tasks plugin's (`📅 2026-12-30`). A link goes before
 * it, never after.
 */
internal object LineEnding {
    private const val DATE = "[📅⏳🛫✅➕❌]\\uFE0F?[ \\t]*${CalendarDate.ISO_PATTERN}"
    private const val BLOCK_ID = "\\^[\\w-]+"

    /** One or more in a row, or none, each with the space before it. */
    const val PATTERN = "(?:[ \\t]+(?:$DATE|$BLOCK_ID))*"

    private val AT_END = Regex("$PATTERN$")

    /** [line] with [link] in it, before what must end it. */
    fun linked(line: String, link: String): String {
        val end = AT_END.find(line)?.range?.first ?: line.length
        return line.take(end) + link + line.drop(end)
    }
}
