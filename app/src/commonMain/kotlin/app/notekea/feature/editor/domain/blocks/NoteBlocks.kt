package app.notekea.feature.editor.domain.blocks

import app.notekea.core.common.lineEndAt

/** A block holds the blank lines after it, so every character is in one block. */
class NoteBlocks private constructor(private val starts: IntArray, private val textLength: Int) {
    val size: Int get() = starts.size

    fun start(index: Int): Int = starts[index]

    fun end(index: Int): Int = starts.getOrElse(index + 1) { textLength }

    fun at(offset: Int): Int {
        var low = 0
        var high = starts.lastIndex

        while (low < high) {
            val middle = (low + high + 1) / 2
            if (starts[middle] <= offset) low = middle else high = middle - 1
        }

        return low
    }

    fun window(selectionMin: Int, selectionMax: Int): IntRange = at(offset = selectionMin)..at(selectionMax)

    /** The line break ending the last block's blank line stays out, or one empty line too many would show. */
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

            return NoteBlocks(starts.toIntArray(), text.length)
        }
    }
}
