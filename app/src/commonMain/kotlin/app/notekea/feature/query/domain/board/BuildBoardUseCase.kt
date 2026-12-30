package app.notekea.feature.query.domain.board

import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.feature.query.domain.QueryRow
import app.notekea.feature.query.domain.QueryValues

class BuildBoardUseCase {
    private val values = QueryValues()

    operator fun invoke(
        rows: List<QueryRow>,
        notes: Collection<NoteEntry>,
        groupBy: String,
        statuses: List<String>
    ): List<BoardColumn> {
        val byPath = notes.associateBy { it.file.path }

        val order = if (KnownProperty.isStatus(groupBy)) statuses else emptyList()

        // A value in another case ("todo") goes in its status's column ("TODO"), not its own.
        val grouped = rows.mapNotNull { row ->
            byPath[row.path]?.let { entry ->
                val value = valueOf(entry, groupBy)
                val known = order.firstOrNull { it.equals(value, true) }
                (known ?: value) to cardOf(entry, groupBy)
            }
        }

        val others = grouped
            .mapNotNull { it.first }
            .filter {
                it !in order
            }.distinct()
            .sorted()

        return (order + others).map { value ->
            BoardColumn(value, grouped.filter { it.first == value }.map { it.second })
        }
    }

    private fun valueOf(entry: NoteEntry, key: String): String? {
        val property = entry.metadata.propertyNamed(key)

        val value = property?.value ?: return null
        if (value is PropertyValue.Other || values.isEmpty(value)) return null

        return value.texts
            .firstOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    private fun cardOf(entry: NoteEntry, groupBy: String): BoardCard {
        val shown = entry.metadata.properties.filterNot { property ->
            PropertyKeys.isSame(property.key, groupBy) || PropertyKeys.isTags(property.key)
        }

        return BoardCard(entry.file.path, shown, entry.metadata.tags)
    }
}
