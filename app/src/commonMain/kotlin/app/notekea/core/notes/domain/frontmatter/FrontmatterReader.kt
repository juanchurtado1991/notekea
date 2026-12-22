package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.NoteMetadata

/**
 * Types each property by its text, as Obsidian does: list, checkbox, number, date (`YYYY-MM-DD`) or text; others are
 * [PropertyValue.Other], and non-YAML lines make it [FrontmatterContent.Invalid].
 */
class FrontmatterReader {
    private val momentFormat = MomentFormat()

    fun read(header: String): FrontmatterContent {
        val frontmatter = FrontmatterBlocks.of(header) ?: return FrontmatterContent.None

        invalidLine(frontmatter)?.let {
            return FrontmatterContent.Invalid(it)
        }

        val properties = frontmatter.blocks.mapNotNull { block ->
            block.key?.let { NoteProperty(it, valueOf(block)) }
        }

        return FrontmatterContent.Properties(properties)
    }

    /**
     * Tags, aliases and title, keys in any case, each read alone so a malformed one is left out without losing the
     * others. Text is split, tags at commas and spaces, aliases at commas; tags lose their `#`.
     */
    fun metadataOf(header: String): NoteMetadata {
        val blocks = FrontmatterBlocks.of(header)?.blocks.orEmpty()

        val tags = valuesOf(blocks = blocks, keys = TAG_KEYS, separators = TAG_SEPARATORS)
            .map { it.removePrefix(YamlValues.COMMENT_MARK).trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        return NoteMetadata(
            tags,
            valuesOf(blocks, ALIAS_KEYS, ALIAS_SEPARATORS),
            blockOf(blocks, TITLE_KEYS)
                ?.let {
                    yamlOf(block = it) as? YamlNode.Text
                }?.text
                ?.trim()
                ?.ifBlank { null }
        )
    }

    private fun valuesOf(
        blocks: List<FrontmatterBlocks.Block>,
        keys: Set<String>,
        separators: Regex
    ): List<String> {
        val node = blockOf(blocks, keys)?.let { yamlOf(it) }

        val values = when (node) {
            is YamlNode.Items -> node.items
            is YamlNode.Text -> node.text.split(separators)
            null -> emptyList()
        }

        return values
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    private fun blockOf(
        blocks: List<FrontmatterBlocks.Block>,
        keys: Set<String>
    ): FrontmatterBlocks.Block? = blocks.firstOrNull {
        it.key?.lowercase() in keys
    }

    /** A list, a text, or null for anything else. */
    private fun yamlOf(block: FrontmatterBlocks.Block): YamlNode? {
        val inline = block.inlineValue
        val continuation = block.continuation.filter { isValueLine(it) }

        return when {
            inline in YamlValues.BLOCK_SCALARS -> {
                val separator = if (inline.startsWith(LITERAL_MARK)) NL else SPACE
                YamlNode.Text(continuation.joinToString(separator) { it.trim() })
            }

            continuation.isNotEmpty() -> {
                continuationNode(inline, continuation)
            }

            inline.startsWith(YamlValues.INLINE_OPEN) -> {
                YamlNode.Items(items = YamlValues.inlineItems(inline)).takeIf {
                    inline.endsWith(YamlValues.INLINE_CLOSE)
                }
            }

            else -> {
                scalarOf(inline)?.let { YamlNode.Text(it) }
            }
        }
    }

    // Items under the key, or a plain text that goes on over several lines; a nested map is neither.
    private fun continuationNode(inline: String, continuation: List<String>): YamlNode? {
        val lines = continuation.map { it.trim() }
        val isItems = inline.isEmpty() && lines.all { it.startsWith(YamlValues.ITEM_MARK) }

        if (isItems) {
            // An empty item, or one that is only a comment, is no item.
            val items = lines.mapNotNull {
                scalarOf(it.removePrefix(YamlValues.ITEM_MARK).trim())
            }

            return YamlNode.Items(items)
        }

        val isText = lines.none {
            it.startsWith(YamlValues.ITEM_MARK) || KEY_PART in it
        }

        val text = (listOf(inline) + lines).joinToString(SPACE)

        return if (isText) scalarOf(text)?.let { YamlNode.Text(it) } else null
    }

    /**
     * Quoted text without its quotes, plain text as written; null for a YAML null, a map, a comment (`tags: #recipe`)
     * or plain text YAML refuses (`a: b`).
     */
    private fun scalarOf(text: String): String? = when {
        YamlValues.isQuoted(text) -> YamlValues.unquoted(text)
        text.lowercase() in YAML_NULLS -> null
        text.startsWith(YamlValues.COMMENT_MARK) -> null
        text.startsWith(MAP_OPEN) || KEY_PART in text -> null
        else -> text
    }

    private sealed interface YamlNode {
        data class Items(val items: List<String>) : YamlNode

        data class Text(val text: String) : YamlNode
    }

    fun valueOf(block: FrontmatterBlocks.Block): PropertyValue {
        val inline = block.inlineValue

        // A comment line under a property is no part of its value: it made the value unreadable (bug hunt S6).
        val continuation = block.continuation.filter { isValueLine(it) }

        val isList = block.key?.lowercase() in YamlValues.LIST_KEYS

        return when {
            continuation.isNotEmpty() -> {
                continuationValue(block, inline, continuation)
            }

            inline in YamlValues.BLOCK_SCALARS -> {
                PropertyValue.Other(
                    block.lines.joinToString(NL)
                )
            }

            inline.startsWith(YamlValues.INLINE_OPEN) &&
                inline.endsWith(YamlValues.INLINE_CLOSE) -> {
                PropertyValue.Items(YamlValues.inlineItems(inline))
            }

            isList -> {
                PropertyValue.Items(YamlValues.scalarItems(inline))
            }

            else -> {
                scalarValue(inline)
            }
        }
    }

    /** A list of items, or a nested value the form leaves to the source. */
    private fun continuationValue(
        block: FrontmatterBlocks.Block,
        inline: String,
        continuation: List<String>
    ): PropertyValue {
        val isItems = inline.isEmpty() &&
            continuation.all { it.trimStart().startsWith(YamlValues.ITEM_MARK) }

        if (!isItems) return PropertyValue.Other(block.lines.joinToString(NL))

        val items = continuation.map {
            YamlValues.unquoted(
                it.trimStart().removePrefix(YamlValues.ITEM_MARK).trim()
            )
        }

        return PropertyValue.Items(items.filter { it.isNotEmpty() })
    }

    /** A checkbox, a number, a date or text. */
    fun scalarValue(text: String): PropertyValue {
        val lowered = text.lowercase()

        return when {
            YamlValues.isQuoted(text) -> {
                PropertyValue.Text(
                    YamlValues.unquoted(text)
                )
            }

            lowered == YamlValues.TRUE || lowered == YamlValues.FALSE -> {
                PropertyValue.Checkbox(lowered == YamlValues.TRUE)
            }

            YamlValues.NUMBER.matches(text) -> {
                PropertyValue.Number(text)
            }

            else -> {
                momentFormat
                    .parseDate(text, MomentFormat.ISO_DATE)
                    ?.let { PropertyValue.Date(it) }
                    ?: PropertyValue.Text(text)
            }
        }
    }

    /** 1-based; null when every line is a YAML property. */
    private fun invalidLine(frontmatter: FrontmatterBlocks): Int? {
        var line = 0
        val keys = mutableSetOf<String>()

        frontmatter.blocks.forEach { block ->
            block.lines.forEachIndexed { index, text ->
                line++
                val isKeyLine = index == 0 && block.key != null
                val isDuplicate = isKeyLine && !keys.add(block.key)
                val isBadLine = isDuplicate || (!isKeyLine && !isContinuation(text))
                if (isBadLine) return line
            }
        }

        return null
    }

    private fun isValueLine(line: String): Boolean {
        val isComment = YamlValues.isComment(line)
        return line.isNotBlank() && !isComment
    }

    private fun isContinuation(line: String): Boolean =
        line.isBlank() ||
            line.first().isWhitespace() ||
            line.startsWith(YamlValues.ITEM_MARK) ||
            line.startsWith(YamlValues.COMMENT_MARK)

    private companion object {
        const val KEY_PART = ": "
        const val LITERAL_MARK = "|"
        const val MAP_OPEN = "{"
        const val NL = "\n"
        const val SPACE = " "
        val ALIAS_KEYS = setOf("aliases", "alias")
        val ALIAS_SEPARATORS = Regex(",")
        val TAG_KEYS = setOf("tags", "tag")
        val TAG_SEPARATORS = Regex("[,\\s]+")
        val TITLE_KEYS = setOf("title")
        val YAML_NULLS = setOf("", "null", "~")
    }
}
