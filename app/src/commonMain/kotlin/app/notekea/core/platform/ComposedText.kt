package app.notekea.core.platform

// Below it every character is its own composed form.
private const val FIRST_COMBINING_MARK = '\u0300'

// The vowels and last consonants of a Korean syllable written apart.
private val SYLLABLE_ENDS = '\u1160'..'\u11FF'

private val COMBINING = setOf(
    CharCategory.NON_SPACING_MARK,
    CharCategory.COMBINING_SPACING_MARK,
    CharCategory.ENCLOSING_MARK
)

/**
 * This text with each accent joined to its letter (Unicode NFC), as a keyboard types it: a disk may hold the name
 * "Café" as `e` and a separate accent, which is equal to nothing typed.
 */
fun String.composed(): String = if (none { it >= FIRST_COMBINING_MARK }) this else normalizedNfc(this)

internal expect fun normalizedNfc(text: String): String

/** [original] [composed] as [text], and where in [original] each piece of it is: what is found in one is in the other. */
class ComposedText(private val original: String) {
    val text: String = original.composed()

    // Where each character of [text] starts in [original]; null when they are the same.
    private val starts: List<Int>? = if (text == original) null else startsOf()

    /** The characters of [original] that [range] of [text] stands for. */
    fun placeOf(range: IntRange): IntRange {
        if (starts == null) return range
        val end = starts.getOrElse(range.last + 1) { original.length }
        return starts[range.first] until end
    }

    // Letter by letter, each with the marks after it, as they are composed.
    private fun startsOf(): List<Int> = buildList {
        var start = 0

        while (start < original.length) {
            var end = start + 1
            while (end < original.length && isJoined(original[end])) end++
            repeat(original.substring(start, end).composed().length) { add(start + it) }
            start = end
        }
    }

    private fun isJoined(char: Char): Boolean = char.category in COMBINING || char in SYLLABLE_ENDS
}
