package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.common.StringPatterns

/** Byte order mark and line breaks are kept so untouched blocks stay byte for byte. */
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

    fun blockOf(key: String): Block? = blocks.firstOrNull { it.key == key }

    fun blockNamed(key: String): Block? = blocks.firstOrNull { it.isNamed(key) }

    data class Block(val lines: List<String>, val key: String?) {
        fun isNamed(key: String): Boolean = this.key?.let { PropertyKeys.isSame(it, key) } == true

        private val afterKey: String
            get() = lines.first().substringAfter(KEY_SEPARATOR, StringPatterns.EMPTY)

        val inlineValue: String
            get() = YamlValues.withoutComment(afterKey)

        val keyComment: String
            get() = afterKey.substringAfter(inlineValue).trimEnd()

        val continuation: List<String>
            get() = lines.drop(1)

        fun withNotes(items: List<Pair<String, String>>): List<String> {
            val values = items.map { it.first }.toSet()
            val notes = mutableMapOf<String?, List<String>>()
            var last: String? = null

            continuation.takeUnless { inlineValue in YamlValues.BLOCK_SCALARS }.orEmpty().forEach { line ->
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

        val inlineList: String?
            get() = (listOf(inlineValue) + continuation.filterNot { YamlValues.isComment(it) })
                .map { YamlValues.withoutComment(it.trim()) }
                .filter { it.isNotEmpty() }
                .joinToString(StringPatterns.SPACE)
                .takeIf { it.startsWith(YamlValues.INLINE_OPEN) && it.endsWith(YamlValues.INLINE_CLOSE) }

        val isListOpen: Boolean
            get() = inlineValue.startsWith(YamlValues.INLINE_OPEN) && inlineList == null
    }

    companion object {
        const val DELIMITER = "---"
        const val KEY_SEPARATOR = ":"
        const val BYTE_ORDER_MARK = "\uFEFF"
        private val TOP_LEVEL_KEY = Regex("^([^\\s#-][^:]*):(\\s|$)")

        fun isDelimiter(line: String): Boolean = line.trimEnd() == DELIMITER

        fun headerOf(properties: String): String =
            if (properties.isBlank()) "" else "$DELIMITER\n$properties\n$DELIMITER\n"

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

        fun of(header: String): FrontmatterBlocks? {
            val prefix = markOf(header)

            val windows = StringPatterns.WINDOWS_NEW_LINE

            val text = header.removePrefix(prefix = prefix).replace(windows, StringPatterns.NEW_LINE)

            if (!text.startsWith(DELIMITER)) return null
            val endsWithLineBreak = text.endsWith(StringPatterns.NEW_LINE)

            val lines = text
                .removeSuffix(suffix = StringPatterns.NEW_LINE)
                .split(StringPatterns.NEW_LINE)

            val lineBreak = if (header.contains(windows)) {
                windows
            } else {
                StringPatterns.NEW_LINE
            }

            return FrontmatterBlocks(
                blocksOf(lines.subList(1, lines.lastIndex)),
                prefix,
                lineBreak,
                endsWithLineBreak
            )
        }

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

        private fun isListClosedIn(lines: List<String>): Boolean = lines
            .takeWhile { keyOf(it) == null }
            .any { YamlValues.withoutComment(it.trim()).endsWith(YamlValues.INLINE_CLOSE) }

        fun isUnderKey(line: String): Boolean =
            line.isBlank() ||
                line.first().isWhitespace() ||
                line.startsWith(YamlValues.ITEM_MARK) ||
                line.startsWith(YamlValues.COMMENT_MARK)

        /** In a block scalar an indented `#` line is text, not a comment. */
        private fun withTrailingNotesApart(block: Block): List<Block> {
            if (block.key == null) return listOf(block)
            val isScalar = block.inlineValue in YamlValues.BLOCK_SCALARS
            val kept = block.lines.dropLastWhile { isNote(it, isScalar) }
            if (kept.size == block.lines.size) return listOf(block)

            return listOf(block.copy(kept), Block(block.lines.drop(kept.size), null))
        }

        private fun isNote(line: String, isScalar: Boolean): Boolean {
            val text = if (isScalar) line else line.trimStart()
            val isComment = text.startsWith(YamlValues.COMMENT_MARK)
            return text.isEmpty() || isComment
        }
    }
}
