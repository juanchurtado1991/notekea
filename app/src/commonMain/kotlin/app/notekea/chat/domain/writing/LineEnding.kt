package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.domain.time.CalendarDate

/**
 * What must end its line to be read: a block id, the fields of the Tasks plugin's (`🔁 every week ⏫ 📅 2026-12-30`),
 * and the pipe that closes a table's row. A link goes before it, never after.
 */
internal object LineEnding {
    // A sign may be followed by the mark that draws it in color, then its value.
    private const val SIGNED = "\\uFE0F?[ \\t]*"
    private const val DATE = "[📅📆🗓⏳⌛🛫✅➕❌]$SIGNED${CalendarDate.ISO_PATTERN}"
    private const val PRIORITY = "[🔺⏫🔼🔽⏬]\\uFE0F?"
    private const val RECURRENCE = "🔁$SIGNED[A-Za-z0-9, !]*[A-Za-z0-9!]"
    private const val WHEN_DONE = "🏁$SIGNED[A-Za-z]+"
    private const val TASK_IDS = "(?:🆔|⛔)$SIGNED[\\w-]+(?:[ \\t]*,[ \\t]*[\\w-]+)*"
    private const val FIELD = "(?:$DATE|$PRIORITY|$RECURRENCE|$WHEN_DONE|$TASK_IDS)"
    private const val BLOCK_ID = "[ \\t]+\\^[\\w-]+"

    // One or more in a row in any order, or none, each with the space before it. The plugin reads its fields back from
    // the line's end, past the tags among them.
    private val AT_END = Regex("(?:[ \\t]*$FIELD(?:[ \\t]+${MarkdownSyntax.TAG.pattern})*|$BLOCK_ID)*$")

    // Web links in a row at the end, in their brackets or not: "It opens at 9. ([a.org](https://a.org))".
    private val LINKS_AT_END = Regex("(?:[ \\t(]*+${MarkdownPatterns.WEB_LINK.pattern}[ \\t),]*+)++$")

    /** [line] with [link] in it, before what must end it. */
    fun linked(line: String, link: String): String {
        val end = startOf(line)
        return line.take(end) + link + line.drop(end)
    }

    /** What [line] says, without what must end it nor the links of its pages before it. */
    fun saidIn(line: String): String = line.take(startOf(line)).replace(LINKS_AT_END, "")

    // Where what must end [line] starts, the space before it too: its end when nothing must.
    private fun startOf(line: String): Int {
        val pipe = TableRow.closingPipeOf(line)
        if (pipe != null) return line.take(pipe).trimEnd().length
        return AT_END.find(line)?.range?.first ?: line.length
    }
}
