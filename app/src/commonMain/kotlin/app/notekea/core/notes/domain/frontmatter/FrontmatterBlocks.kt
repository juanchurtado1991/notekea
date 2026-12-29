package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.StringPatterns

/**
 * A frontmatter header cut into top-level properties: each [Block] is a key line with the lines under it; a keyless one
 * holds what is of none, as the lines before the first or one that is no YAML. [toHeader] keeps byte order mark and
 * line breaks, so untouched blocks stay byte for byte.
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
        return prefix + lines.joinToString(lineBreak) + end
    }

    /** The one written exactly as [key]. */
    fun blockOf(key: String): Block? = blocks.firstOrNull { it.key == key }

    /** The one [key] is read from, however the note names it ([PropertyKeys.isSame]). */
    fun blockNamed(key: String): Block? = blocks.firstOrNull { it.isNamed(key) }

    /** One top-level property ([key] as written), or lines of none (null key). */
    data class Block(
        val lines: List<String>,
        val key: String?
    ) {
        /** Whether [key] is read from this property. */
        fun isNamed(key: String): Boolean = this.key?.let { PropertyKeys.isSame(it, key) } == true

        private val afterKey: String
            get() = lines.first().substringAfter(KEY_SEPARATOR, StringPatterns.EMPTY)

        /** After the key's colon on its first line, trimmed, without the comment there. */
        val inlineValue: String
            get() = YamlValues.withoutComment(afterKey)

        /** What ends the key's line after [inlineValue], with the space before it (` # for now`); empty for none. */
        val keyComment: String
            get() = afterKey.substringAfter(inlineValue).trimEnd()

        val continuation: List<String>
            get() = lines.drop(1)

        /**
         * The lines of [items], each with its value, in place of its own, with its comment and blank lines: each stays
         * after the item it was after, or after the one before that when it is gone.
         */
        fun withNotes(items: List<Pair<String, String>>): List<String> {
            val values = items.map { it.first }.toSet()
            val notes = mutableMapOf<String?, List<String>>()
            var last: String? = null

            continuation.takeUnless { inlineValue in YamlValues.BLOCK_SCALARS }.orEmpty().forEach { line ->
                // An item with only a comment (`- # later`) is a comment; one with nothing is no item, and goes.
                val isNote = line.isBlank() || YamlValues.isComment(line.trimStart().removePrefix(YamlValues.ITEM_MARK))
                val value = YamlValues.unquoted(YamlValues.itemOf(line))

                when {
                    isNote -> notes[last] = notes[last].orEmpty() + line
                    value in values -> last = value
                }
            }

            return notes[null].orEmpty() +
                items.flatMap { (value, line) -> listOf(line) + notes.remove(value).orEmpty() }
        }

        /** Its inline list (`[a, b]`) on one line, whether written on one or over several; null for another value. */
        val inlineList: String?
            get() = (listOf(inlineValue) + continuation.filterNot { YamlValues.isComment(it) })
                .map { YamlValues.withoutComment(it.trim()) }
                .filter { it.isNotEmpty() }
                .joinToString(StringPatterns.SPACE)
                .takeIf { it.startsWith(YamlValues.INLINE_OPEN) && it.endsWith(YamlValues.INLINE_CLOSE) }

        /** Whether an inline list starts here and the lines so far do not close it. */
        val isListOpen: Boolean
            get() = inlineValue.startsWith(YamlValues.INLINE_OPEN) && inlineList == null
    }

    companion object {
        const val DELIMITER = "---"
        const val KEY_SEPARATOR = ":"
        const val BYTE_ORDER_MARK = "\uFEFF"
        private val TOP_LEVEL_KEY = Regex("^([^\\s#-][^:]*):(\\s|$)")

        /** `---` with nothing after it but spaces, as Obsidian reads it. */
        fun isDelimiter(line: String): Boolean = line.trimEnd() == DELIMITER

        /** Empty when [properties] is blank. */
        fun headerOf(properties: String): String =
            if (properties.isBlank()) "" else "$DELIMITER\n$properties\n$DELIMITER\n"

        /**
         * The index of the line closing the frontmatter [lines] open with (after a byte order mark); null when not
         * opened or never closed.
         */
        fun closingLineOf(lines: List<String>): Int? {
            val isOpened = lines.firstOrNull()?.let {
                isDelimiter(it.removePrefix(BYTE_ORDER_MARK))
            }

            if (isOpened != true) return null

            return (1 until lines.size).firstOrNull { isDelimiter(lines[it]) }
        }

        fun markOf(header: String): String = if (header.startsWith(BYTE_ORDER_MARK)) {
            BYTE_ORDER_MARK
        } else {
            StringPatterns.EMPTY
        }

        /** Null when the note has no frontmatter. */
        fun of(header: String): FrontmatterBlocks? {
            val prefix = markOf(header)

            val windows = StringPatterns.WINDOWS_NEW_LINE

            val text = header.removePrefix(prefix = prefix).replace(
                windows,
                StringPatterns.NEW_LINE
            )

            if (!text.startsWith(DELIMITER)) return null
            val endsWithLineBreak = text.endsWith(StringPatterns.NEW_LINE)

            val lines = text
                .removeSuffix(
                    suffix = StringPatterns.NEW_LINE
                ).split(StringPatterns.NEW_LINE)

            val lineBreak = if (header.contains(windows)) {
                windows
            } else {
                StringPatterns.NEW_LINE
            }

            return FrontmatterBlocks(
                blocksOf(
                    lines.subList(1, lines.lastIndex)
                ),
                prefix,
                lineBreak,
                endsWithLineBreak
            )
        }

        /** Null when [line] is not a property's first line. */
        fun keyOf(line: String): String? = TOP_LEVEL_KEY
            .find(line)
            ?.groupValues
            ?.get(1)
            ?.trim()

        private fun blocksOf(lines: List<String>): List<Block> {
            val blocks = mutableListOf<Block>()

            lines.forEachIndexed { index, line ->
                val key = keyOf(line)
                val last = blocks.lastOrNull()
                val isInList = last?.isListOpen == true && isListClosedIn(lines.drop(index))

                if (key == null && last != null && (isUnderKey(line) || isInList)) {
                    blocks[blocks.lastIndex] = last.copy(last.lines + line)
                } else {
                    blocks += Block(listOf(line), key)
                }
            }

            return blocks.flatMap { withTrailingNotesApart(it) }
        }

        /** Whether a list still open before [lines] ends in them, ahead of the next property. */
        private fun isListClosedIn(lines: List<String>): Boolean = lines
            .takeWhile { keyOf(it) == null }
            .any { YamlValues.withoutComment(it.trim()).endsWith(YamlValues.INLINE_CLOSE) }

        /** Whether [line], which has no key of its own, can be of the property above it. */
        fun isUnderKey(line: String): Boolean =
            line.isBlank() ||
                line.first().isWhitespace() ||
                line.startsWith(YamlValues.ITEM_MARK) ||
                line.startsWith(YamlValues.COMMENT_MARK)

        /**
         * [block] with its trailing blank and comment lines set apart in a keyless block, so a change leaves them. In a
         * block scalar an indented `#` line is text.
         */
        private fun withTrailingNotesApart(block: Block): List<Block> {
            if (block.key == null) return listOf(block)
            val isScalar = block.inlineValue in YamlValues.BLOCK_SCALARS
            val kept = block.lines.dropLastWhile { isNote(it, isScalar) }
            if (kept.size == block.lines.size) return listOf(block)

            return listOf(
                block.copy(kept),
                Block(
                    block.lines.drop(kept.size),
                    null
                )
            )
        }

        private fun isNote(line: String, isScalar: Boolean): Boolean {
            val text = if (isScalar) line else line.trimStart()
            val isComment = text.startsWith(YamlValues.COMMENT_MARK)
            return text.isEmpty() || isComment
        }
    }
}
