package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat

/**
 * Rewrites only one property's lines; everything else stays byte for byte. A value keeps the property's style (block or
 * inline list, quoting), quoted only when YAML needs it.
 */
class FrontmatterPatch {
    private val momentFormat = MomentFormat()
    private val reader = FrontmatterReader()

    /** Unchanged when the note has no such property. */
    fun set(header: String, key: String, value: PropertyValue): String {
        val frontmatter = FrontmatterBlocks.of(header) ?: return header
        val old = frontmatter.blockOf(key) ?: return header

        // The value it already has is kept as written: `record: off` rewritten as `record: "off"` would change a
        // note's frontmatter though nothing in it did.
        val isSame = valueOf(header = header, key = key) == value

        if (isSame) return header

        val keyText = old.lines.first().substringBefore(FrontmatterBlocks.KEY_SEPARATOR)

        val lines = linesOf(keyText, value, old)

        // Another value is its source as written, its comments included.
        val written = if (value is PropertyValue.Other) {
            lines
        } else {
            withComment(lines, old)
        }

        val block = FrontmatterBlocks.Block(written, key)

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

    /**
     * [lines] with the comment that ended [old]'s key line (`status: draft # for now`), while the value fits on one
     * line.
     */
    private fun withComment(lines: List<String>, old: FrontmatterBlocks.Block): List<String> {
        val written = old
            .lines
            .first()
            .substringAfter(
                FrontmatterBlocks.KEY_SEPARATOR,
                StringPatterns.EMPTY
            ).trim()

        val comment = written.removePrefix(YamlValues.withoutComment(written))
        val keepsComment = comment.isNotEmpty() && lines.size == 1

        return if (keepsComment) listOf(lines.single() + comment) else lines
    }

    /** A new frontmatter is made with [lineBreak] when the note has none. */
    fun add(
        header: String,
        key: String,
        value: PropertyValue,
        lineBreak: String = StringPatterns.NEW_LINE
    ): String {
        // A note without frontmatter keeps its byte order mark before the new one.
        val frontmatter = FrontmatterBlocks.of(header) ?: FrontmatterBlocks(
            emptyList(),
            FrontmatterBlocks.markOf(header),
            lineBreak
        )

        val block = FrontmatterBlocks.Block(
            linesOf(key, value, null),
            key
        )

        return frontmatter.copy(frontmatter.blocks + block).toHeader()
    }

    /** No frontmatter at all once only blank lines are left. */
    fun remove(header: String, key: String): String {
        val frontmatter = FrontmatterBlocks.of(header) ?: return header

        val blocks = frontmatter.blocks.filterNot { it.key == key }

        val isEmpty = blocks.all { block ->
            block.key == null && block.lines.all { it.isBlank() }
        }

        return if (isEmpty) frontmatter.prefix else frontmatter.copy(blocks).toHeader()
    }

    /** Its value untouched. */
    fun rename(header: String, from: String, to: String): String {
        val frontmatter = FrontmatterBlocks.of(header) ?: return header
        val old = frontmatter.blockOf(from) ?: return header
        val first = old.lines.first()

        val renamed = to + FrontmatterBlocks.KEY_SEPARATOR +
            first.substringAfter(FrontmatterBlocks.KEY_SEPARATOR)

        val block = old.copy(
            listOf(renamed) + old.continuation,
            to
        )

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

        if (value is PropertyValue.Items) {
            return itemLines(keyText, value.items, quote, old)
        }

        if (value is PropertyValue.Other) return value.source.split(StringPatterns.NEW_LINE)

        return listOf(
            keyLine(
                keyText,
                scalarText(value, quote)
            )
        )
    }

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
            momentFormat.format(LocalMoment(value.date), ISO_DATE)
        }

        is PropertyValue.Items, is PropertyValue.Other -> {
            StringPatterns.EMPTY
        }
    }

    /** In the style the property had: inline (`[a, b]`), comma-separated (`a, b`) or block items. */
    private fun itemLines(
        keyText: String,
        items: List<String>,
        quote: Char?,
        old: FrontmatterBlocks.Block?
    ): List<String> {
        // A new list with nothing in it is written `[]`, as Obsidian writes one: a bare key reads as no value.
        val isNewEmpty = old == null && items.isEmpty()
        if (isNewEmpty) return listOf(keyText + KEY_VALUE_SEPARATOR + EMPTY_LIST)

        // Items left as they were keep their quotes; only new ones are written, quoted when YAML needs it.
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
                listOf(
                    keyLine(keyText, StringPatterns.EMPTY)
                )
            }

            isInlineList -> {
                listOf(
                    keyLine(
                        keyText,
                        YamlValues.INLINE_OPEN + joined + YamlValues.INLINE_CLOSE
                    )
                )
            }

            inline.isNotEmpty() -> {
                listOf(
                    keyLine(keyText, joined)
                )
            }

            else -> {
                listOf(
                    keyLine(keyText, StringPatterns.EMPTY)
                ) +
                    written.map {
                        indentOf(old = old) + YamlValues.ITEM_MARK + StringPatterns.SPACE + it
                    }
            }
        }
    }

    /**
     * Whether an unbracketed value on the key's line becomes an inline list: two or more items, unless it is a list
     * key's comma-separated text.
     */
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

    /** Two spaces by default, as Obsidian writes them. */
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
        const val ISO_DATE = MomentFormat.ISO_DATE
    }
}
