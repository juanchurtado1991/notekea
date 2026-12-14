package app.notekea.query.domain

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue

/**
 * The notes a query found as the Kanban board's columns (the developer, 2026-12-14): grouped by one property, by
 * default the status, whose columns are the person's statuses in their order, even empty, then any other value the
 * notes have; another property's columns are its values in order. Notes without it close the board, when there are any.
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

        val grouped = rows.mapNotNull { row ->
            byPath[row.path]?.let { entry -> valueOf(entry = entry, key = groupBy) to cardOf(entry = entry) }
        }

        val order = if (KnownProperty.isStatus(key = groupBy)) statuses else emptyList()
        val others = grouped.mapNotNull { it.first }.filter { it !in order }.distinct().sorted()

        val columns = (order + others).map { value ->
            BoardColumn(value = value, cards = grouped.filter { it.first == value }.map { it.second })
        }

        val none = grouped.filter { it.first == null }.map { it.second }

        return if (none.isEmpty()) columns else columns + BoardColumn(value = null, cards = none)
    }

    // The value a card is grouped by: a list's first item; blank, nested or missing, none.
    private fun valueOf(entry: NoteEntry, key: String): String? {
        val property = entry.metadata.properties.firstOrNull { it.key.equals(other = key, ignoreCase = true) }
        val value = property?.value ?: return null
        if (value is PropertyValue.Other || values.isEmpty(value = value)) return null
        return values.textsOf(value = value).firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun cardOf(entry: NoteEntry): BoardCard {
        val due = entry.metadata.properties
            .firstOrNull { it.key.equals(other = KnownProperty.DUE.key, ignoreCase = true) }
            ?.value as? PropertyValue.Date

        return BoardCard(path = entry.file.path, due = due?.date, tags = entry.metadata.tags)
    }
}
