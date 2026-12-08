package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.notes.domain.CardLine

/**
 * A note's text cut into blocks at its blank lines and its headings, so the editor lays out only the blocks on screen;
 * in a deck's note, study cards one after another stay one block, drawn as cards. A block holds the blank lines after
 * it, up to the next one: every character of the note is in one block.
 */
class NoteBlocks private constructor(
    private val starts: IntArray,
    private val textLength: Int
) {
    val size: Int get() = starts.size

    fun start(index: Int): Int = starts[index]

    /** Where the block ends, not included: the start of the next block, or the end of the text. */
    fun end(index: Int): Int = starts.getOrElse(index = index + 1) { textLength }

    /** The block holding the character at [offset]; the last one for the end of the text. */
    fun at(offset: Int): Int {
        var low = 0
        var high = starts.lastIndex

        while (low < high) {
            val middle = (low + high + 1) / 2
            if (starts[middle] <= offset) low = middle else high = middle - 1
        }

        return low
    }

    /** The blocks a selection from [selectionMin] to [selectionMax] touches: the ones the editor shows as text. */
    fun window(
        selectionMin: Int,
        selectionMax: Int
    ): IntRange = at(offset = selectionMin)..at(offset = selectionMax)

    /**
     * Where the text of the blocks of [window] ends, not included. The line break that ends the last block's blank
     * line stays out, or the text would show one empty line too many; the note's last block has none to leave out.
     */
    fun textEnd(window: IntRange): Int = end(index = window.last).let { end ->
        if (end < textLength) end - 1 else end
    }

    override fun equals(other: Any?): Boolean =
        other is NoteBlocks &&
            textLength == other.textLength &&
            starts.contentEquals(other.starts)

    override fun hashCode(): Int = starts.contentHashCode() * HASH_PRIME + textLength

    companion object {
        private const val HASH_PRIME = 31
        private const val HEADING_MARK = '#'
        private const val MAX_HEADING_LEVEL = 6
        private const val CARD_MARK = ':'
        private const val SCHEDULE_START = "<!--SR:"

        fun of(text: CharSequence, isDeck: Boolean = false): NoteBlocks {
            val starts = mutableListOf(0)
            // Fences as every other reader takes them: only a fence of the same character, as long, closes one.
            val fences = FenceTracker()
            var lineStart = 0
            var isAfterBlank = false
            var hasContent = false
            var isAfterCard = false

            while (lineStart < text.length) {
                val lineEnd = text
                    .indexOf(
                        char = NEW_LINE_CHAR,
                        startIndex = lineStart
                    ).takeIf { it >= 0 } ?: text.length

                val textStart = (lineStart until lineEnd).firstOrNull {
                    !text[it].isWhitespace()
                }

                // An indented line after a blank one goes on with the list item or the code above it.
                val isHeading = isHeading(text = text, start = lineStart, end = lineEnd)

                val isCard =
                    isDeck &&
                        !isHeading &&
                        isCard(text = text, start = lineStart, end = lineEnd)

                val opensBlock =
                    textStart == lineStart &&
                        (isAfterBlank || isHeading) &&
                        hasContent &&
                        !fences.isOpen &&
                        !(isCard && isAfterCard)

                if (opensBlock) starts += lineStart

                if (textStart != null) {
                    hasContent = true
                    isAfterCard = isCard && !fences.isOpen
                }

                fences.read(text = text, start = lineStart, end = lineEnd)

                isAfterBlank = textStart == null
                lineStart = lineEnd + 1
            }

            return NoteBlocks(
                starts = starts.toIntArray(),
                textLength = text.length
            )
        }

        // Read on every key: only a line with the card's mark is copied to be read.
        private fun isCard(text: CharSequence, start: Int, end: Int): Boolean {
            var isMarked = text.startsWith(prefix = SCHEDULE_START, startIndex = start)
            var index = start

            while (!isMarked && index < end - 1) {
                isMarked = text[index] == CARD_MARK && text[index + 1] == CARD_MARK
                index++
            }

            if (!isMarked) return false
            val line = text.substring(startIndex = start, endIndex = end)
            return CardLine.of(line = line) != null || CardLine.isSchedule(line = line)
        }

        /** A line of one to six `#` and a space, as the outline reads headings: it opens a block with no blank line. */
        private fun isHeading(text: CharSequence, start: Int, end: Int): Boolean {
            val marks = (start until end).takeWhile {
                text[it] == HEADING_MARK
            }.size

            return marks in 1..MAX_HEADING_LEVEL &&
                start + marks < end &&
                text[start + marks].isWhitespace()
        }
    }
}
