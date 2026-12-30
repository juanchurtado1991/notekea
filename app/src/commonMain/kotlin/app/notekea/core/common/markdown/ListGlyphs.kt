package app.notekea.core.common.markdown

/** Glyphs replace one character each so items don't move when the cursor enters them. */
object ListGlyphs {
    const val ICON_ROOM = "\u2003\u2002"

    const val BULLET = '•'

    const val INDENT = '\u2002'
    private const val BULLETS = "-*+"
    private const val BOX_START = '['
    private val STATE_IN_BOX = 1..1

    /** Every box is laid out as an empty one, so a checked task's text stands where the others' does. */
    fun of(line: String): String {
        val item = MarkdownSyntax.LIST_ITEM.find(line) ?: return ""
        val (indent, mark, gap, box) = item.destructured
        val start = INDENT.toString().repeat(indent.length)

        return when {
            box.isNotEmpty() -> start + box.replaceRange(STATE_IN_BOX, MarkdownSyntax.TASK_OPEN_STATE.toString())
            mark in BULLETS -> start + BULLET + gap
            else -> start + mark + gap
        }
    }

    fun isBullet(char: Char): Boolean = char in BULLETS

    fun boxIn(shown: String): Int? = shown.indexOf(char = BOX_START).takeIf { it >= 0 }
}
