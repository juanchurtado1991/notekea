package app.notekea.editor.domain

import app.notekea.core.domain.lineEndAt

/**
 * A note's text cut into blocks at its blank lines and its headings, so the editor lays out only the blocks on screen;
 * a file's line, a divider and a code block are blocks of their own ([NoteCard]), and so are a deck's study cards, one
 * after another. A block holds the blank lines after it: every character of the note is in one block.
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

        /** The blocks of [text]; the line [written] starts is being typed: not a study card, nor code's fence, yet. */
        fun of(text: CharSequence, isDeck: Boolean = false, written: Int? = null): NoteBlocks {
            val starts = mutableListOf(0)
            val reader = BlockReader(text = text, isDeck = isDeck, written = written)
            var line = LineRead()
            var lineStart = 0

            while (lineStart < text.length) {
                val lineEnd = text.lineEndAt(index = lineStart)
                line = reader.read(before = line, start = lineStart, end = lineEnd)
                if (line.opensBlock) starts += lineStart
                lineStart = lineEnd + 1
            }

            return NoteBlocks(
                starts = starts.toIntArray(),
                textLength = text.length
            )
        }
    }
}
