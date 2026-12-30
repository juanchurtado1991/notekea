package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.NoteMetadata

class FrontmatterReader {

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

    fun metadataOf(header: String): NoteMetadata {
        val frontmatter = FrontmatterBlocks.of(header) ?: return NoteMetadata.NONE

        val tags = valuesOf(frontmatter, KnownProperty.TAGS.key, TAG_SEPARATORS)
            .map { it.removePrefix(YamlValues.COMMENT_MARK).trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        return NoteMetadata(
            tags,
            valuesOf(frontmatter, ALIASES, ALIAS_SEPARATORS),
            frontmatter
                .blockNamed(TITLE)
                ?.let {
                    yamlOf(block = it) as? YamlNode.Text
                }?.text
                ?.trim()
                ?.ifBlank { null }
        )
    }

    private fun valuesOf(
        frontmatter: FrontmatterBlocks,
        key: String,
        separators: Regex
    ): List<String> {
        val node = frontmatter.blockNamed(key)?.let { yamlOf(it) }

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

    private fun yamlOf(block: FrontmatterBlocks.Block): YamlNode? {
        val inline = block.inlineValue
        val continuation = block.continuation.filter { isValueLine(it) }
        val list = block.inlineList

        return when {
            list != null -> {
                YamlNode.Items(YamlValues.inlineItems(list))
            }

            inline in YamlValues.BLOCK_SCALARS -> {
                val separator = if (inline.startsWith(LITERAL_MARK)) NL else SPACE
                YamlNode.Text(continuation.joinToString(separator) { it.trim() })
            }

            continuation.isNotEmpty() -> {
                continuationNode(inline, continuation)
            }

            inline.startsWith(YamlValues.INLINE_OPEN) -> {
                null
            }

            else -> {
                scalarOf(inline)?.let { YamlNode.Text(it) }
            }
        }
    }

    private fun continuationNode(inline: String, continuation: List<String>): YamlNode? {
        val lines = continuation.map { it.trim() }
        val isItems = inline.isEmpty() && lines.all { it.startsWith(YamlValues.ITEM_MARK) }

        if (isItems) {
            val items = lines.mapNotNull {
                scalarOf(YamlValues.itemOf(it))
            }

            return YamlNode.Items(items)
        }

        val isText = lines.none {
            it.startsWith(YamlValues.ITEM_MARK) || KEY_PART in it
        }

        val text = (listOf(inline) + lines).joinToString(SPACE)

        return if (isText) scalarOf(text)?.let { YamlNode.Text(it) } else null
    }

    private fun scalarOf(text: String): String? = when {
        YamlValues.isQuoted(text) -> YamlValues.unquoted(text)
        text.lowercase() in YAML_NULLS -> null
        text.startsWith(MAP_OPEN) || KEY_PART in text -> null
        else -> text
    }

    private sealed interface YamlNode {
        data class Items(val items: List<String>) : YamlNode

        data class Text(val text: String) : YamlNode
    }

    fun valueOf(block: FrontmatterBlocks.Block): PropertyValue {
        val inline = block.inlineValue

        val continuation = block.continuation.filter { isValueLine(it) }

        val isList = block.key?.lowercase() in YamlValues.LIST_KEYS
        val list = block.inlineList

        return when {
            list != null -> {
                PropertyValue.Items(YamlValues.inlineItems(list))
            }

            continuation.isNotEmpty() -> {
                continuationValue(block, inline, continuation)
            }

            inline in YamlValues.BLOCK_SCALARS -> {
                PropertyValue.Other(block.lines.joinToString(NL))
            }

            isList -> {
                PropertyValue.Items(YamlValues.scalarItems(inline))
            }

            else -> {
                scalarValue(inline)
            }
        }
    }

    private fun continuationValue(
        block: FrontmatterBlocks.Block,
        inline: String,
        continuation: List<String>
    ): PropertyValue {
        val isItems = inline.isEmpty() &&
            continuation.all { it.trimStart().startsWith(YamlValues.ITEM_MARK) }

        if (!isItems) return PropertyValue.Other(block.lines.joinToString(NL))

        val items = continuation.map {
            YamlValues.unquoted(YamlValues.itemOf(it))
        }

        return PropertyValue.Items(items.filter { it.isNotEmpty() })
    }

    fun scalarValue(text: String): PropertyValue {
        val lowered = text.lowercase()

        return when {
            YamlValues.isQuoted(text) -> {
                PropertyValue.Text(YamlValues.unquoted(text))
            }

            lowered == YamlValues.TRUE || lowered == YamlValues.FALSE -> {
                PropertyValue.Checkbox(lowered == YamlValues.TRUE)
            }

            YamlValues.NUMBER.matches(text) -> {
                PropertyValue.Number(text)
            }

            else -> {
                CalendarDate
                    .ofExactIso(text)
                    ?.let { PropertyValue.Date(it) }
                    ?: PropertyValue.Text(text)
            }
        }
    }

    private fun invalidLine(frontmatter: FrontmatterBlocks): Int? {
        var line = 0
        val keys = mutableSetOf<String>()

        frontmatter.blocks.forEach { block ->
            block.lines.forEachIndexed { index, text ->
                line++
                val isKeyLine = index == 0 && block.key != null
                val isDuplicate = isKeyLine && !keys.add(block.key)
                val isBadLine = isDuplicate || (!isKeyLine && !FrontmatterBlocks.isUnderKey(text))
                if (isBadLine) return line
            }
        }

        return null
    }

    private fun isValueLine(line: String): Boolean {
        val isComment = YamlValues.isComment(line)
        return line.isNotBlank() && !isComment
    }

    private companion object {
        const val KEY_PART = ": "
        const val LITERAL_MARK = "|"
        const val MAP_OPEN = "{"
        const val NL = "\n"
        const val SPACE = " "
        val ALIASES = "aliases"
        val ALIAS_SEPARATORS = Regex(",")
        val TAG_SEPARATORS = Regex("[,\\s]+")
        val TITLE = "title"
        val YAML_NULLS = setOf("", "null", "~")
    }
}
