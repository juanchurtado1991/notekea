package app.notekea.core.common.text

class ComposedPlaces(private val original: String) {
    val text: String = original.composed()

    private val starts: List<Int>? = if (text == original) null else startsOf()

    fun placeOf(range: IntRange): IntRange {
        if (starts == null) return range
        val end = starts.getOrElse(range.last + 1) { original.length }
        return starts[range.first] until end
    }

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

    private companion object {
        val COMBINING = setOf(
            CharCategory.NON_SPACING_MARK,
            CharCategory.COMBINING_SPACING_MARK,
            CharCategory.ENCLOSING_MARK
        )

        // The vowels and last consonants of a Korean syllable written apart.
        val SYLLABLE_ENDS = '\u1160'..'\u11FF'
    }
}
