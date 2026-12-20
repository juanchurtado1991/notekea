package app.notekea.core.domain.markdown

/**
 * What a list item's marks look like, each in place of one character of the note: the editor's text field and the
 * drawn blocks show the same ones, so an item stays where it is when the cursor enters it.
 */
object ListGlyphs {
    /** Room for an icon before a text: a callout's title, or a file's name. */
    const val ICON_ROOM = "\u2003\u2002"

    const val BULLET = '•'

    /** A space before an item's mark: wider than a space, so what is nested is seen apart. */
    const val INDENT = '\u2002'
    private const val BULLETS = "-*+"
    private const val BOX_START = '['

    /** How the marks that open [line], an item's without a quote's marks, are shown; empty for another line. */
    fun of(line: String): String {
        val item = MarkdownSyntax.LIST_ITEM.find(input = line) ?: return ""
        val (indent, mark, gap, box) = item.destructured
        val start = INDENT.toString().repeat(n = indent.length)

        return when {
            box.isNotEmpty() -> start + box.replace(oldChar = 'X', newChar = 'x')
            mark in BULLETS -> start + BULLET + gap
            else -> start + mark + gap
        }
    }

    /** Whether [char] is a bulleted item's marker: `-`, `*` or `+`. */
    fun isBullet(char: Char): Boolean = char in BULLETS

    /** Where a task's box starts in the marks [shown], as [of] gives them; null without one. */
    fun boxIn(shown: String): Int? = shown.indexOf(char = BOX_START).takeIf { it >= 0 }
}
