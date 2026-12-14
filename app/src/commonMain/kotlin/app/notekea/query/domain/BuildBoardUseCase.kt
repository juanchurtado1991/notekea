package app.notekea.query.domain

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue

/**
 * The notes a query found as the Kanban board's columns (the developer, 2026-12-14): grouped by one property, by
 * default the status, whose columns are the person's statuses in their order, even empty, then any other value the
 * notes have; another property's columns are its values in order. Notes without it are on no column (the developer,
 * 2026-12-14: the board shows the statuses only); the table lists them.
 */
class BuildBoardUseCase {
    private val values = QueryValues()

    operator fun invoke(
        rows: List<QueryRow>,
        notes: Collection<NoteEntry>,
        groupBy: String,
        statuses: List<String>
    ): List<BoardColumn> {
        val byPath = notes.associateBy { it.file.path }

        val order = if (KnownProperty.isStatus(key = groupBy)) statuses else emptyList()

        // A value written in another case ("todo") goes in its status's column ("TODO"), not in one of its own.
        val grouped = rows.mapNotNull { row ->
            byPath[row.path]?.let { entry ->
                val value = valueOf(entry = entry, key = groupBy)
                val known = order.firstOrNull { it.equals(other = value, ignoreCase = true) }
                (known ?: value) to cardOf(entry = entry, groupBy = groupBy)
            }
        }

        val others = grouped
            .mapNotNull { it.first }
            .filter {
                it !in order
            }
            .distinct()
            .sorted()

        return (order + others).map { value ->
            BoardColumn(
                value = value,
                cards = grouped.filter { it.first == value }.map { it.second }
            )
        }
    }

    // The value a card is grouped by: a list's first item; blank, nested or missing, none.
    private fun valueOf(entry: NoteEntry, key: String): String? {
        val property = entry
            .metadata
            .properties
            .firstOrNull { it.key.equals(other = key, ignoreCase = true) }

        val value = property?.value ?: return null
        if (value is PropertyValue.Other || values.isEmpty(value = value)) return null

        return values
            .textsOf(value = value)
            .firstOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    private fun cardOf(entry: NoteEntry, groupBy: String): BoardCard {
        val shown = entry.metadata.properties.filterNot { property ->
            property.key.equals(other = groupBy, ignoreCase = true) ||
                property.key.equals(other = KnownProperty.TAGS.key, ignoreCase = true)
        }

        return BoardCard(path = entry.file.path, properties = shown, tags = entry.metadata.tags)
    }
}
