package app.notekea.core.domain

/**
 * Plain text pieces, named once so no logic holds a bare `" "` or `'\n'`. Markdown's marks live in
 * [app.notekea.core.domain.markdown.MarkdownSyntax].
 */
object StringPatterns {
    const val EMPTY = ""
    const val SPACE = " "
    const val SPACE_CHAR = ' '
    const val TAB_CHAR = '\t'
    const val NEW_LINE = "\n"
    const val NEW_LINE_CHAR = '\n'

    const val BLANK_LINE = "\n\n"
    const val WINDOWS_NEW_LINE = "\r\n"
    const val HYPHEN = "-"
    const val UNDERSCORE_CHAR = '_'
    const val ZERO_CHAR = '0'

    /** Of a character class: the marks that choose how an emoji is drawn (⚠️, 1️⃣), which are of no word. */
    const val EMOJI_MARKS = "\\u20D0-\\u20FF\\uFE00-\\uFE0F"

    val WHITESPACE = Regex("\\s+")

    /** One blank line or more, spaces on them or not: what parts two paragraphs. */
    val PARAGRAPH_BREAK = Regex("\\n\\s*\\n")

    fun isIndent(char: Char): Boolean = char == SPACE_CHAR || char == TAB_CHAR
}
