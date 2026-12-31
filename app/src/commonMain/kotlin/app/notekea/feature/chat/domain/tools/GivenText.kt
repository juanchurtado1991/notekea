package app.notekea.feature.chat.domain.tools

import app.notekea.core.common.StringPatterns

/** Which characters of a note the model was given, whichever calls gave them. */
internal class GivenText(text: String) {
    private val isGiven = BooleanArray(text.length) { text[it].isWhitespace() }

    val isWhole: Boolean get() = isGiven.all { it }

    fun give(range: IntRange) {
        range.forEach { if (it in isGiven.indices) isGiven[it] = true }
    }

    companion object {
        /** Where each of [pieces], in the order of [text], has its paragraphs. */
        fun placesOf(text: String, pieces: List<String>, start: Int = 0): List<List<IntRange>> {
            var from = start

            return pieces.map { piece ->
                piece
                    .split(StringPatterns.PARAGRAPH_BREAK)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .mapNotNull { paragraph ->
                        val at = text.indexOf(paragraph, from)
                        if (at < 0) return@mapNotNull null
                        from = at + paragraph.length
                        at until from
                    }
            }
        }
    }
}
