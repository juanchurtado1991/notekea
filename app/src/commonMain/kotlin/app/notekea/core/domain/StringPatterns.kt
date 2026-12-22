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

    val WHITESPACE = Regex("\\s+")

    fun isIndent(char: Char): Boolean = char == SPACE_CHAR || char == TAB_CHAR
}
