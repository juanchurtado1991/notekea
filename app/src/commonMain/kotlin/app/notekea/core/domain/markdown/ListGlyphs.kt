package app.notekea.core.domain.markdown

/**
 * List marks shown in place of one note character each, the same in the editor and the drawn blocks, so an item does
 * not move when the cursor enters it.
 */
object ListGlyphs {
    /** Room for an icon before a text: a callout's title, or a file's name. */
    const val ICON_ROOM = "\u2003\u2002"

    const val BULLET = '•'

    /** Wider than a space, so nesting is seen. */
    const val INDENT = '\u2002'
    private const val BULLETS = "-*+"
    private const val BOX_START = '['

    /** How the marks that open [line] are shown, without quote marks; empty for another line. */
    fun of(line: String): String {
        val item = MarkdownSyntax.LIST_ITEM.find(line) ?: return ""
        val (indent, mark, gap, box) = item.destructured
        val start = INDENT.toString().repeat(indent.length)

        return when {
            box.isNotEmpty() -> start + box.replace('X', 'x')
            mark in BULLETS -> start + BULLET + gap
            else -> start + mark + gap
        }
    }

    fun isBullet(char: Char): Boolean = char in BULLETS

    /** Where a task's box starts in [shown]; null without one. */
    fun boxIn(shown: String): Int? = shown.indexOf(char = BOX_START).takeIf { it >= 0 }
}
