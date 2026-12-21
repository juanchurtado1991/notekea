package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.StringPatterns

/**
 * A frontmatter block (`NoteDocument.header`) cut into its top-level properties: each [Block] is a key's line with the
 * lines under it, and one without a key holds what comes before the first property. [toHeader] writes it back with the
 * same byte order mark and line breaks, so blocks left alone stay byte for byte.
 */
data class FrontmatterBlocks(
    val blocks: List<Block>,
    val prefix: String = StringPatterns.EMPTY,
    val lineBreak: String = StringPatterns.NEW_LINE,
    val endsWithLineBreak: Boolean = true
) {
    fun toHeader(): String {
        val lines = listOf(DELIMITER) + blocks.flatMap { it.lines } + DELIMITER
        val end = if (endsWithLineBreak) lineBreak else StringPatterns.EMPTY
        return prefix + lines.joinToString(separator = lineBreak) + end
    }

    /** The block of [key], or null. */
    fun blockOf(key: String): Block? = blocks.firstOrNull { it.key == key }

    /** The block of the property [key] names in any case (`Status` from Obsidian for `status`), or null. */
    fun blockNamed(key: String): Block? = blocks.firstOrNull {
        it.key.equals(other = key, ignoreCase = true)
    }

    /** One top-level property ([key] as written), or the lines before the first one (null key). */
    data class Block(
        val lines: List<String>,
        val key: String?
    ) {
        /** What follows the key's colon on its first line, trimmed, without a comment after it. */
        val inlineValue: String
            get() = lines
                .first()
                .substringAfter(delimiter = KEY_SEPARATOR, missingDelimiterValue = "")
                .trim()
                .let { YamlValues.withoutComment(text = it) }

        /** The lines under the key's line. */
        val continuation: List<String>
            get() = lines.drop(n = 1)
    }

    companion object {
        const val DELIMITER = "---"
        const val KEY_SEPARATOR = ":"
        const val BYTE_ORDER_MARK = "\uFEFF"
        private val TOP_LEVEL_KEY = Regex(pattern = "^([^\\s#-][^:]*):(\\s|$)")

        /**
         * Whether [line] opens or closes a frontmatter block: `---` with nothing after it but spaces, as Obsidian
         * reads it. `NoteDocument` and the metadata reader share it, so task offsets and the body agree.
         */
        fun isDelimiter(line: String): Boolean = line.trimEnd() == DELIMITER

        /** The header that holds the properties' lines [properties] between its delimiters; empty without them. */
        fun headerOf(properties: String): String =
            if (properties.isBlank()) "" else "$DELIMITER\n$properties\n$DELIMITER\n"

        /**
         * The index of the line that closes the frontmatter [lines] open with (after a byte order mark), by
         * [isDelimiter]; null when they open with none or it is never closed. `NoteDocument` reads a text alike.
         */
        fun closingLineOf(lines: List<String>): Int? {
            val isOpened = lines.firstOrNull()?.let {
                isDelimiter(line = it.removePrefix(prefix = BYTE_ORDER_MARK))
            }

            if (isOpened != true) return null

            return (1 until lines.size).firstOrNull { isDelimiter(line = lines[it]) }
        }

        /** The byte order mark [header] opens with, or nothing. */
        fun markOf(header: String): String = if (header.startsWith(prefix = BYTE_ORDER_MARK)) {
            BYTE_ORDER_MARK
        } else {
            StringPatterns.EMPTY
        }

        /** The blocks of [header], or null when the note has no frontmatter. */
        fun of(header: String): FrontmatterBlocks? {
            val prefix = markOf(header = header)

            val windows = StringPatterns.WINDOWS_NEW_LINE

            val text = header.removePrefix(prefix = prefix).replace(
                oldValue = windows,
                newValue = StringPatterns.NEW_LINE
            )

            if (!text.startsWith(prefix = DELIMITER)) return null
            val endsWithLineBreak = text.endsWith(suffix = StringPatterns.NEW_LINE)

            val lines = text.removeSuffix(
                suffix = StringPatterns.NEW_LINE
            ).split(StringPatterns.NEW_LINE)

            val lineBreak = if (header.contains(other = windows)) {
                windows
            } else {
                StringPatterns.NEW_LINE
            }

            return FrontmatterBlocks(
                blocks = blocksOf(
                    lines = lines.subList(fromIndex = 1, toIndex = lines.lastIndex)
                ),
                prefix = prefix,
                lineBreak = lineBreak,
                endsWithLineBreak = endsWithLineBreak
            )
        }

        /** The key [line] starts, or null when it is not a property's first line. */
        fun keyOf(line: String): String? = TOP_LEVEL_KEY
            .find(input = line)
            ?.groupValues
            ?.get(1)
            ?.trim()

        private fun blocksOf(lines: List<String>): List<Block> {
            val blocks = mutableListOf<Block>()

            lines.forEach { line ->
                val key = keyOf(line = line)
                val last = blocks.lastOrNull()

                if (key == null && last != null) {
                    blocks[blocks.lastIndex] = last.copy(lines = last.lines + line)
                } else {
                    blocks += Block(lines = listOf(line), key = key)
                }
            }

            return blocks.flatMap { withTrailingNotesApart(block = it) }
        }

        /**
         * [block] with its ending blank and comment lines in a keyless block of their own, so a property set, removed
         * or merged leaves them. In a block scalar (`|`, `>`) an indented `#` line is text: only lines at the margin
         * are set apart.
         */
        private fun withTrailingNotesApart(block: Block): List<Block> {
            if (block.key == null) return listOf(block)
            val isScalar = block.inlineValue in YamlValues.BLOCK_SCALARS
            val kept = block.lines.dropLastWhile { isNote(line = it, isScalar = isScalar) }
            if (kept.size == block.lines.size) return listOf(block)

            return listOf(
                block.copy(lines = kept),
                Block(
                    lines = block.lines.drop(n = kept.size),
                    key = null
                )
            )
        }

        private fun isNote(line: String, isScalar: Boolean): Boolean {
            val text = if (isScalar) line else line.trimStart()
            val isComment = text.startsWith(prefix = YamlValues.COMMENT_MARK)
            return text.isEmpty() || isComment
        }
    }
}
