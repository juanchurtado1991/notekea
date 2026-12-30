package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.common.StringPatterns

class FrontmatterPatch {
    private val reader = FrontmatterReader()

    fun set(header: String, key: String, value: PropertyValue): String {
        val frontmatter = FrontmatterBlocks.of(header) ?: return header
        val old = frontmatter.blockOf(key) ?: return header

        // An unchanged value is kept as written, so `record: off` is not rewritten as `record: "off"`.
        val isSame = valueOf(header = header, key = key) == value

        if (isSame) return header

        val keyText = old.lines.first().substringBefore(FrontmatterBlocks.KEY_SEPARATOR)

        val block = FrontmatterBlocks.Block(linesOf(keyText, value, old), key)

        return frontmatter
            .copy(
                frontmatter.blocks.map {
                    if (it === old) block else it
                }
            ).toHeader()
    }

    private fun valueOf(
        header: String,
        key: String
    ): PropertyValue? = (reader.read(header = header) as? FrontmatterContent.Properties)
        ?.properties
        ?.firstOrNull { it.key == key }
        ?.value

    fun add(
        header: String,
        key: String,
        value: PropertyValue,
        lineBreak: String = StringPatterns.NEW_LINE
    ): String {
        val frontmatter = FrontmatterBlocks.of(header) ?: FrontmatterBlocks(
            emptyList(),
            FrontmatterBlocks.markOf(header),
            lineBreak
        )

        val block = FrontmatterBlocks.Block(linesOf(key, value, null), key)

        return frontmatter.copy(frontmatter.blocks + block).toHeader()
    }

    fun remove(header: String, key: String): String {
        val frontmatter = FrontmatterBlocks.of(header) ?: return header

        val blocks = frontmatter.blocks.filterNot { it.key == key }

        val isEmpty = blocks.all { block ->
            block.key == null && block.lines.all { it.isBlank() }
        }

        return if (isEmpty) frontmatter.prefix else frontmatter.copy(blocks).toHeader()
    }

    fun rename(header: String, from: String, to: String): String {
        val frontmatter = FrontmatterBlocks.of(header) ?: return header
        val old = frontmatter.blockOf(from) ?: return header
        val first = old.lines.first()

        val renamed = to + FrontmatterBlocks.KEY_SEPARATOR +
            first.substringAfter(FrontmatterBlocks.KEY_SEPARATOR)

        val block = old.copy(listOf(renamed) + old.continuation, to)

        return frontmatter
            .copy(
                frontmatter.blocks.map {
                    if (it === old) block else it
                }
            ).toHeader()
    }

    private fun linesOf(
        keyText: String,
        value: PropertyValue,
        old: FrontmatterBlocks.Block?
    ): List<String> {
        val inline = old?.inlineValue.orEmpty()

        val quote = inline.firstOrNull()?.takeIf { YamlValues.isQuoted(inline) }

        val written = when (value) {
            is PropertyValue.Other -> return value.source.split(StringPatterns.NEW_LINE)
            is PropertyValue.Items -> writtenItems(keyText, value.items, quote, old)
            else -> Written(keyLine(keyText, scalarText(value, quote)))
        }

        if (old == null) return listOf(written.keyLine) + written.items.map { it.second }

        return listOf(written.keyLine + old.keyComment) + old.withNotes(written.items)
    }

    private class Written(val keyLine: String, val items: List<Pair<String, String>> = emptyList())

    private fun scalarText(value: PropertyValue, quote: Char?): String = when (value) {
        is PropertyValue.Text -> {
            YamlValues.written(value.text, quote)
        }

        is PropertyValue.Number -> {
            value.text
        }

        is PropertyValue.Checkbox -> {
            if (value.isChecked) YamlValues.TRUE else YamlValues.FALSE
        }

        is PropertyValue.Date -> {
            value.date.iso
        }

        is PropertyValue.Items, is PropertyValue.Other -> {
            StringPatterns.EMPTY
        }
    }

    private fun writtenItems(
        keyText: String,
        items: List<String>,
        quote: Char?,
        old: FrontmatterBlocks.Block?
    ): Written {
        // An empty new list is written `[]`: a bare key reads as no value.
        val isNewEmpty = old == null && items.isEmpty()
        if (isNewEmpty) return Written(keyText + KEY_VALUE_SEPARATOR + EMPTY_LIST)

        val kept = old?.let { YamlValues.writtenItems(it) }.orEmpty()

        val inline = old?.inlineValue.orEmpty()

        val written = items.map { item ->
            kept[item] ?: if (inline.isEmpty()) {
                YamlValues.written(item, quote)
            } else {
                YamlValues.writtenInline(item, quote)
            }
        }

        val joined = written.joinToString(ITEM_SEPARATOR)

        val isInlineList = inline.startsWith(YamlValues.INLINE_OPEN) ||
            becomesInlineList(
                inline,
                items.size,
                quote,
                old?.key
            )

        return when {
            items.isEmpty() -> {
                Written(keyLine(keyText, StringPatterns.EMPTY))
            }

            isInlineList -> {
                Written(keyLine(keyText, YamlValues.INLINE_OPEN + joined + YamlValues.INLINE_CLOSE))
            }

            inline.isNotEmpty() -> {
                Written(keyLine(keyText, joined))
            }

            else -> {
                val start = indentOf(old = old) + YamlValues.ITEM_MARK + StringPatterns.SPACE

                Written(keyLine(keyText, StringPatterns.EMPTY), items.zip(written.map { start + it }))
            }
        }
    }

    private fun becomesInlineList(
        inline: String,
        itemCount: Int,
        quote: Char?,
        key: String?
    ): Boolean {
        val isCommaList = key?.lowercase() in YamlValues.LIST_KEYS && quote == null

        return inline.isNotEmpty() &&
            itemCount >= MIN_LIST_ITEMS &&
            !isCommaList
    }

    private fun indentOf(old: FrontmatterBlocks.Block?): String = old
        ?.continuation
        ?.firstOrNull { it.trimStart().startsWith(YamlValues.ITEM_MARK) }
        ?.takeWhile { it.isWhitespace() } ?: DEFAULT_INDENT

    private fun keyLine(keyText: String, value: String): String = if (value.isEmpty()) {
        keyText + FrontmatterBlocks.KEY_SEPARATOR
    } else {
        keyText + KEY_VALUE_SEPARATOR +
            value
    }

    private companion object {
        const val DEFAULT_INDENT = "  "
        const val EMPTY_LIST = "[]"
        const val ITEM_SEPARATOR = ", "
        const val MIN_LIST_ITEMS = 2
        const val KEY_VALUE_SEPARATOR = ": "
    }
}
