package app.notekea.editor.domain

import app.notekea.core.domain.lineEndAt

/**
 * A note's text cut into blocks at blank lines and headings, so the editor lays out only the blocks on screen; cards
 * ([NoteCard]) and a deck's study cards are blocks of their own. A block holds the blank lines after it, so every
 * character is in one block.
 */
class NoteBlocks private constructor(
    private val starts: IntArray,
    private val textLength: Int
) {
    val size: Int get() = starts.size

    fun start(index: Int): Int = starts[index]

    /** Where the block ends, exclusive: the start of the next block, or the end of the text. */
    fun end(index: Int): Int = starts.getOrElse(index + 1) { textLength }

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
    ): IntRange = at(offset = selectionMin)..at(selectionMax)

    /**
     * Where the text of [window]'s blocks ends, exclusive. The line break ending the last block's blank line stays out,
     * or the text would show one empty line too many.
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

        /**
         * The blocks of [text]; the line starting at [written] is being typed, so it is not yet a study card or a code
         * fence.
         */
        fun of(text: CharSequence, isDeck: Boolean = false, written: Int? = null): NoteBlocks {
            val starts = mutableListOf(0)
            val reader = BlockReader(text, isDeck, written)
            var line = LineRead()
            var lineStart = 0

            while (lineStart < text.length) {
                val lineEnd = text.lineEndAt(lineStart)
                line = reader.read(line, lineStart, lineEnd)
                if (line.opensBlock) starts += lineStart
                lineStart = lineEnd + 1
            }

            return NoteBlocks(
                starts.toIntArray(),
                text.length
            )
        }
    }
}
