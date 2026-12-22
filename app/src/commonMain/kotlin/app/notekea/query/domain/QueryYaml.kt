package app.notekea.query.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.frontmatter.YamlValues

// Keys, conditions and orders are read whatever their case and spacing (`Filters:`, `Is empty`, `Descending`), as a
// person types them by hand, and a comment after a value is left out as on a note's own frontmatter.

/**
 * A query as the YAML of its `query` code block: `filters` (each a `property`, a `condition` and a `value`), `sort` (a
 * `property` and an `order`, or the property alone) and `columns`, every part optional, read with the frontmatter's
 * own blocks; [read] names the first line it cannot.
 */
class QueryYaml {
    private val frontmatterReader = FrontmatterReader()

    fun read(text: String): QueryParse {
        val header = FrontmatterBlocks.headerOf(text.trimEnd())

        val blocks = FrontmatterBlocks.of(header)?.blocks.orEmpty()

        var query = VaultQuery()
        var line = 1

        blocks.forEach { block ->
            val blockLine = line
            line += block.lines.size

            if (block.key == null) {
                val offset = block.lines.indexOfFirst {
                    !isIgnored(it)
                }

                if (offset >= 0) {
                    return QueryParse.Invalid(blockLine + offset, QueryProblem.UNKNOWN_KEY)
                }

                return@forEach
            }

            query = when (QueryCondition.wordsOf(block.key)) {
                FILTERS -> {
                    when (val filters = filtersOf(block, blockLine)) {
                        is Read.Done -> query.copy(filters.value)
                        is Read.Failed -> return filters.invalid
                    }
                }

                SORT -> {
                    when (val sort = sortOf(block, blockLine)) {
                        is Read.Done -> query.copy(sort = sort.value)
                        is Read.Failed -> return sort.invalid
                    }
                }

                COLUMNS -> {
                    query.copy(
                        columns =
                            columnsOf(block) ?: return unknownKey(blockLine)
                    )
                }

                else -> {
                    return QueryParse.Invalid(blockLine, QueryProblem.UNKNOWN_KEY)
                }
            }
        }

        return QueryParse.Valid(query)
    }

    fun write(query: VaultQuery): String {
        val lines = mutableListOf<String>()
        if (query.filters.isNotEmpty()) lines += FILTERS + KEY_END

        query.filters.forEach { lines += filterLines(it) }

        query.sort?.let { sort ->
            lines += SORT + KEY_END
            lines += NESTED + PROPERTY + KEY_VALUE + YamlValues.written(sort.property)
            lines += NESTED + ORDER + KEY_VALUE + if (sort.isDescending) DESCENDING else ASCENDING
        }

        query.columns?.let { columns ->
            val written = columns
                .joinToString(ITEM_SEPARATOR) { YamlValues.writtenInline(it) }

            lines +=
                COLUMNS + KEY_VALUE + YamlValues.INLINE_OPEN + written + YamlValues.INLINE_CLOSE
        }

        return lines.joinToString(NL)
    }

    private fun filterLines(filter: QueryFilter): List<String> {
        val parts = listOfNotNull(
            filter
                .property
                .takeIf { filter.condition.needsProperty }
                ?.let {
                    PROPERTY to YamlValues.written(it)
                },
            CONDITION to filter.condition.written,
            filter
                .value
                .takeIf { filter.condition.needsValue }
                ?.let {
                    VALUE to writtenValue(it)
                }
        )

        return parts.mapIndexed { index, (key, value) ->
            (if (index == 0) ITEM_START else ITEM_NEXT) + key + KEY_VALUE + value
        }
    }

    /** A value is always read back as text, so a number or a date needs no quotes to stay one. */
    private fun writtenValue(text: String): String = if (frontmatterReader.scalarValue(
            text = text
        ) is PropertyValue.Text
    ) {
        YamlValues.written(text)
    } else {
        text
    }

    private fun filtersOf(block: FrontmatterBlocks.Block, line: Int): Read<List<QueryFilter>> {
        if (block.inlineValue.isNotEmpty()) {
            return Read.Failed(
                QueryParse.Invalid(line, QueryProblem.MISSING_PART)
            )
        }

        val filters = mutableListOf<QueryFilter>()
        var parts = mutableMapOf<String, String>()
        var partsLine = line

        block.continuation.forEachIndexed { index, text ->
            if (isIgnored(text)) return@forEachIndexed
            val isNewItem = text.trimStart().startsWith(YamlValues.ITEM_MARK)

            if (isNewItem && parts.isNotEmpty()) {
                val filter = filterOf(parts) ?: return failure(
                    parts,
                    partsLine
                )

                filters += filter
                parts = mutableMapOf()
            }

            if (isNewItem) partsLine = line + index + 1

            val (key, value) = partOf(text)
                ?: return Read.Failed(unknownKey(line + index + 1))

            if (key !in FILTER_KEYS) return Read.Failed(unknownKey(line + index + 1))
            parts[key] = value
        }

        if (parts.isNotEmpty()) {
            val filter = filterOf(parts) ?: return failure(parts, partsLine)
            filters += filter
        }

        return Read.Done(filters)
    }

    /** The filter of [parts], or null when one is missing or its condition is unknown. */
    private fun filterOf(parts: Map<String, String>): QueryFilter? {
        val condition = parts[CONDITION]?.let { QueryCondition.of(it) } ?: return null

        val property = parts[PROPERTY].orEmpty()
        val value = parts[VALUE].orEmpty()

        // "is" with an empty value keeps the notes that have the property: written so, it is read back so.
        val isHeld = condition == QueryCondition.IS && VALUE in parts

        val isValued =
            !condition.needsValue ||
                value.isNotBlank() ||
                isHeld

        val isWhole = (!condition.needsProperty || property.isNotBlank()) && isValued

        return QueryFilter(
            condition = condition,
            property = property,
            value = value
        ).takeIf { isWhole }
    }

    private fun failure(parts: Map<String, String>, line: Int): Read.Failed {
        val isUnknown = parts[CONDITION]?.let {
            QueryCondition.of(text = it) == null
        } == true

        val problem = if (isUnknown) QueryProblem.UNKNOWN_CONDITION else QueryProblem.MISSING_PART

        return Read.Failed(
            QueryParse.Invalid(line, problem)
        )
    }

    private fun sortOf(block: FrontmatterBlocks.Block, line: Int): Read<QuerySort?> {
        if (block.inlineValue.isNotEmpty()) {
            return inlineSortOf(block, line)
        }

        val parts = mutableMapOf<String, String>()

        block.continuation.forEachIndexed { index, text ->
            if (isIgnored(text)) return@forEachIndexed

            val part = partOf(text)?.takeIf {
                it.first in SORT_KEYS
            }
                ?: return Read.Failed(unknownKey(line + index + 1))

            val isOrder = part.first == ORDER
            val written = if (isOrder) QueryCondition.wordsOf(part.second) else part.second
            val isUnknownOrder = isOrder && written !in ORDERS

            if (isUnknownOrder) {
                return Read.Failed(
                    QueryParse.Invalid(
                        line + index + 1,
                        QueryProblem.UNKNOWN_ORDER
                    )
                )
            }

            parts[part.first] = written
        }

        val property = parts[PROPERTY]
            ?: return Read.Failed(
                QueryParse.Invalid(line, QueryProblem.MISSING_PART)
            )

        return Read.Done(
            QuerySort(
                property,
                parts[ORDER] == DESCENDING
            )
        )
    }

    /** `sort: rating`: the property alone, ascending; lines under it as well would say two things. */
    private fun inlineSortOf(block: FrontmatterBlocks.Block, line: Int): Read<QuerySort?> {
        val offset = block.continuation.indexOfFirst {
            !isIgnored(it)
        }

        if (offset >= 0) return Read.Failed(unknownKey(line + offset + 1))

        val property = YamlValues.unquoted(block.inlineValue)

        return Read.Done(QuerySort(property))
    }

    /** The columns of [block], or null when it is no list. */
    private fun columnsOf(block: FrontmatterBlocks.Block): List<String>? = when (
        val value = frontmatterReader.valueOf(block)
    ) {
        is PropertyValue.Items -> value.items
        is PropertyValue.Text -> listOf(value.text).filter { it.isNotBlank() }
        else -> null
    }

    /**
     * The key and the value of a line under a key, without its list mark, indent, comment and quotes: the comment
     * goes first, as on a top-level line, or `value: 3 # stars` is no number.
     */
    private fun partOf(text: String): Pair<String, String>? {
        val line = text.trim().removePrefix(YamlValues.ITEM_MARK).trim()

        if (FrontmatterBlocks.KEY_SEPARATOR !in line) return null
        val key = line.substringBefore(FrontmatterBlocks.KEY_SEPARATOR)
        val value = line.substringAfter(FrontmatterBlocks.KEY_SEPARATOR).trim()

        return QueryCondition.wordsOf(text = key) to YamlValues.unquoted(
            YamlValues.withoutComment(value)
        )
    }

    private fun isIgnored(
        line: String
    ): Boolean = line.isBlank() || YamlValues.isComment(line)

    private fun unknownKey(line: Int) = QueryParse.Invalid(
        line,
        QueryProblem.UNKNOWN_KEY
    )

    /** A part of the block: read, or the reason it cannot be. */
    private sealed interface Read<out T> {
        data class Done<T>(val value: T) : Read<T>

        data class Failed(val invalid: QueryParse.Invalid) : Read<Nothing>
    }

    private companion object {
        const val ASCENDING = "ascending"
        const val COLUMNS = "columns"
        const val CONDITION = "condition"
        const val DESCENDING = "descending"
        const val FILTERS = "filters"
        const val ITEM_NEXT = "    "
        const val ITEM_SEPARATOR = ", "
        const val ITEM_START = "  - "
        const val KEY_END = ":"
        const val KEY_VALUE = ": "
        const val NESTED = "  "
        const val NL = StringPatterns.NEW_LINE
        const val ORDER = "order"
        const val PROPERTY = "property"
        const val SORT = "sort"
        const val VALUE = "value"
        val FILTER_KEYS = setOf(CONDITION, PROPERTY, VALUE)
        val ORDERS = setOf(ASCENDING, DESCENDING)
        val SORT_KEYS = setOf(ORDER, PROPERTY)
    }
}
