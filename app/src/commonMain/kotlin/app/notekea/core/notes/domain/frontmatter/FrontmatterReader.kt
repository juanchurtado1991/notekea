package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.NoteMetadata

/**
 * Reads a note's frontmatter as properties, each typed by what its text shows, as Obsidian does: a list, `true` or
 * `false`, a number, a date (`YYYY-MM-DD`) or text. Nested values and multi-line text are [PropertyValue.Other], kept
 * for the source view; lines that are not YAML properties make it [FrontmatterContent.Invalid]. [metadataOf] reads the
 * names a note goes by (tags, aliases, title) from the same blocks.
 */
class FrontmatterReader {
    private val momentFormat = MomentFormat()

    fun read(header: String): FrontmatterContent {
        val frontmatter = FrontmatterBlocks.of(header = header) ?: return FrontmatterContent.None

        invalidLine(frontmatter = frontmatter)?.let {
            return FrontmatterContent.Invalid(line = it)
        }

        val properties = frontmatter.blocks.mapNotNull { block ->
            block.key?.let { NoteProperty(key = it, value = valueOf(block = block)) }
        }

        return FrontmatterContent.Properties(properties = properties)
    }

    /**
     * What [header]'s frontmatter says the note is filed under and called: its tags (`tags`, or the legacy `tag`), its
     * aliases (`aliases`, `alias`) and its title, keys read whatever their case. Each key is read on its own, as YAML
     * reads it: one of the wrong shape (a map, an unclosed list, a comment) is left out, never the others. A list gives
     * its items; text is split, tags at commas and spaces and aliases at commas; tags lose their `#`.
     */
    fun metadataOf(header: String): NoteMetadata {
        val blocks = FrontmatterBlocks.of(header = header)?.blocks.orEmpty()

        val tags = valuesOf(blocks = blocks, keys = TAG_KEYS, separators = TAG_SEPARATORS)
            .map { it.removePrefix(prefix = YamlValues.COMMENT_MARK).trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        return NoteMetadata(
            tags = tags,
            aliases = valuesOf(blocks = blocks, keys = ALIAS_KEYS, separators = ALIAS_SEPARATORS),
            title = blockOf(blocks = blocks, keys = TITLE_KEYS)
                ?.let {
                    yamlOf(block = it) as? YamlNode.Text
                }
                ?.text
                ?.trim()
                ?.ifBlank { null }
        )
    }

    private fun valuesOf(
        blocks: List<FrontmatterBlocks.Block>,
        keys: Set<String>,
        separators: Regex
    ): List<String> {
        val node = blockOf(blocks = blocks, keys = keys)?.let { yamlOf(block = it) }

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

    /** A property's [block] as YAML reads it: a list, a text, or null for anything else. */
    private fun yamlOf(block: FrontmatterBlocks.Block): YamlNode? {
        val inline = block.inlineValue
        val continuation = block.continuation.filter { isValueLine(line = it) }

        return when {
            inline in YamlValues.BLOCK_SCALARS -> {
                val separator = if (inline.startsWith(prefix = LITERAL_MARK)) NL else SPACE
                YamlNode.Text(text = continuation.joinToString(separator = separator) { it.trim() })
            }

            continuation.isNotEmpty() -> {
                continuationNode(inline = inline, continuation = continuation)
            }

            inline.startsWith(prefix = YamlValues.INLINE_OPEN) -> {
                YamlNode.Items(items = YamlValues.inlineItems(text = inline)).takeIf {
                    inline.endsWith(suffix = YamlValues.INLINE_CLOSE)
                }
            }

            else -> {
                scalarOf(text = inline)?.let { YamlNode.Text(text = it) }
            }
        }
    }

    // Items under the key, or a plain text that goes on over several lines; a nested map is neither.
    private fun continuationNode(inline: String, continuation: List<String>): YamlNode? {
        val lines = continuation.map { it.trim() }
        val isItems = inline.isEmpty() && lines.all { it.startsWith(prefix = YamlValues.ITEM_MARK) }

        if (isItems) {
            // An empty item, or one that is only a comment, is no item.
            val items = lines.mapNotNull {
                scalarOf(text = it.removePrefix(prefix = YamlValues.ITEM_MARK).trim())
            }

            return YamlNode.Items(items = items)
        }

        val isText = lines.none {
            it.startsWith(prefix = YamlValues.ITEM_MARK) || KEY_PART in it
        }

        val text = (listOf(inline) + lines).joinToString(separator = SPACE)

        return if (isText) scalarOf(text = text)?.let { YamlNode.Text(text = it) } else null
    }

    /**
     * A scalar as YAML reads it: quoted text without its quotes, plain text as written; null for a YAML null, a map,
     * a comment (`tags: #recipe` holds none) or plain text YAML refuses (`a: b`).
     */
    private fun scalarOf(text: String): String? = when {
        YamlValues.isQuoted(text = text) -> YamlValues.unquoted(text = text)
        text.lowercase() in YAML_NULLS -> null
        text.startsWith(prefix = YamlValues.COMMENT_MARK) -> null
        text.startsWith(prefix = MAP_OPEN) || KEY_PART in text -> null
        else -> text
    }

    /** A value as [metadataOf] needs it: a list's items, or a text. */
    private sealed interface YamlNode {
        data class Items(val items: List<String>) : YamlNode

        data class Text(val text: String) : YamlNode
    }

    /** The value of a property's [block], typed by its text. */
    fun valueOf(block: FrontmatterBlocks.Block): PropertyValue {
        val inline = block.inlineValue

        // A comment line under a property is no part of its value: it made the value unreadable (bug hunt S6).
        val continuation = block.continuation.filter { isValueLine(line = it) }

        val isList = block.key?.lowercase() in YamlValues.LIST_KEYS

        return when {
            continuation.isNotEmpty() -> {
                continuationValue(block = block, inline = inline, continuation = continuation)
            }

            inline in YamlValues.BLOCK_SCALARS -> {
                PropertyValue.Other(
                    source = block.lines.joinToString(separator = NL)
                )
            }

            inline.startsWith(prefix = YamlValues.INLINE_OPEN) &&
                inline.endsWith(suffix = YamlValues.INLINE_CLOSE) -> {
                PropertyValue.Items(items = YamlValues.inlineItems(text = inline))
            }

            isList -> {
                PropertyValue.Items(items = YamlValues.scalarItems(text = inline))
            }

            else -> {
                scalarValue(text = inline)
            }
        }
    }

    /** Lines under the key: a list of items, or a nested value the form leaves to the source. */
    private fun continuationValue(
        block: FrontmatterBlocks.Block,
        inline: String,
        continuation: List<String>
    ): PropertyValue {
        val isItems = inline.isEmpty() &&
            continuation.all { it.trimStart().startsWith(prefix = YamlValues.ITEM_MARK) }

        if (!isItems) return PropertyValue.Other(source = block.lines.joinToString(separator = NL))

        val items = continuation.map {
            YamlValues.unquoted(
                text = it.trimStart().removePrefix(YamlValues.ITEM_MARK).trim()
            )
        }

        return PropertyValue.Items(items = items.filter { it.isNotEmpty() })
    }

    /** The value that [text] shows on a key's line: a checkbox, a number, a date or text. */
    fun scalarValue(text: String): PropertyValue {
        val lowered = text.lowercase()

        return when {
            YamlValues.isQuoted(text = text) -> {
                PropertyValue.Text(
                    text = YamlValues.unquoted(text = text)
                )
            }

            lowered == YamlValues.TRUE || lowered == YamlValues.FALSE -> {
                PropertyValue.Checkbox(isChecked = lowered == YamlValues.TRUE)
            }

            YamlValues.NUMBER.matches(input = text) -> {
                PropertyValue.Number(text = text)
            }

            else -> {
                momentFormat.parseDate(text = text, pattern = MomentFormat.ISO_DATE)
                    ?.let { PropertyValue.Date(date = it) }
                    ?: PropertyValue.Text(text = text)
            }
        }
    }

    /** The first line that is not part of a YAML property (1-based), or null when every line is. */
    private fun invalidLine(frontmatter: FrontmatterBlocks): Int? {
        var line = 0
        val keys = mutableSetOf<String>()

        frontmatter.blocks.forEach { block ->
            block.lines.forEachIndexed { index, text ->
                line++
                val isKeyLine = index == 0 && block.key != null
                val isDuplicate = isKeyLine && !keys.add(block.key)
                val isBadLine = isDuplicate || (!isKeyLine && !isContinuation(line = text))
                if (isBadLine) return line
            }
        }

        return null
    }

    private fun isValueLine(line: String): Boolean {
        val isComment = line.trimStart().startsWith(prefix = YamlValues.COMMENT_MARK)
        return line.isNotBlank() && !isComment
    }

    private fun isContinuation(line: String): Boolean =
        line.isBlank() ||
            line.first().isWhitespace() ||
            line.startsWith(prefix = YamlValues.ITEM_MARK) ||
            line.startsWith(prefix = YamlValues.COMMENT_MARK)

    private companion object {
        const val KEY_PART = ": "
        const val LITERAL_MARK = "|"
        const val MAP_OPEN = "{"
        const val NL = "\n"
        const val SPACE = " "
        val ALIAS_KEYS = setOf("aliases", "alias")
        val ALIAS_SEPARATORS = Regex(pattern = ",")
        val TAG_KEYS = setOf("tags", "tag")
        val TAG_SEPARATORS = Regex(pattern = "[,\\s]+")
        val TITLE_KEYS = setOf("title")
        val YAML_NULLS = setOf("", "null", "~")
    }
}
