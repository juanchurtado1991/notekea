package app.notekea.core.common.files

import app.notekea.core.common.StringPatterns

/** A leading dot would hide the file, and Windows drops a trailing dot or space. */
internal object TitleAsFileName {
    private const val DOT = '.'

    fun of(
        title: String,
        gap: String,
        longest: Int = Int.MAX_VALUE
    ): String = title
        .replace(ValidateFileNameUseCase.NOTE_NAME_BREAKERS, gap)
        .replace(StringPatterns.WHITESPACE, StringPatterns.SPACE)
        .trimStart(::isDroppedAtEnds)
        .take(longest)
        .dropLastWhile { it.isHighSurrogate() }
        .trimEnd(::isDroppedAtEnds)

    private fun isDroppedAtEnds(char: Char): Boolean = char == DOT || char.isWhitespace()
}
