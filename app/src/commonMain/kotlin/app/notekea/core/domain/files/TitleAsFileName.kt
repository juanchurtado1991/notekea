package app.notekea.core.domain.files

import app.notekea.core.domain.StringPatterns

/**
 * A title as a file or folder name every system keeps and the vault shows: a leading dot would hide it, and Windows
 * drops a dot or a space at its end.
 */
internal object TitleAsFileName {
    private const val DOT = '.'

    /** [title] on one line, [gap] for each character no name takes, at most [longest] long; empty when none is left. */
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
