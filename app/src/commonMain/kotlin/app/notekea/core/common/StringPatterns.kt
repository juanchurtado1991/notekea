package app.notekea.core.common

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

    const val EMOJI_MARKS = "\\u20D0-\\u20FF\\uFE00-\\uFE0F"

    val WHITESPACE = Regex("\\s+")

    val PARAGRAPH_BREAK = Regex("\\n\\s*\\n")

    fun isIndent(char: Char): Boolean = char == SPACE_CHAR || char == TAB_CHAR
}
