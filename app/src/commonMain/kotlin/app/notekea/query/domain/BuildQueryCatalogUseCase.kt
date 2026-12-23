package app.notekea.query.domain

import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue

/**
 * The [QueryCatalog] of the vault's notes: a property's kind is the one most of its notes give it. Names read
 * as one ([PropertyKeys.isSame]) are one property, under the spelling most notes use.
 */
class BuildQueryCatalogUseCase {
    private val names = NaturalNameComparator()

    operator fun invoke(notes: Collection<NoteEntry>): QueryCatalog {
        val spellings = notes
            .flatMap { it.metadata.properties }
            .groupBy { PropertyKeys.nameOf(it.key) }

        val keys = spellings.values.map { found ->
            QueryKey(
                mostOf(found.map { it.key }),
                mostOf(found.map { kindOf(it.value) })
            )
        }

        return QueryCatalog(
            keys.sortedWith(compareBy(names) { it.name }),
            notes
                .flatMapTo(destination = HashSet()) { it.folders }
                .sortedWith(names),
            notes
                .flatMapTo(destination = HashSet()) { it.allTags }
                .sortedWith(names)
        )
    }

    private fun <T> mostOf(found: List<T>): T = found
        .groupingBy { it }
        .eachCount()
        .maxBy { it.value }
        .key

    private fun kindOf(value: PropertyValue): QueryValueKind = when (value) {
        is PropertyValue.Number -> QueryValueKind.NUMBER
        is PropertyValue.Date -> QueryValueKind.DATE
        is PropertyValue.Checkbox -> QueryValueKind.CHECKBOX
        else -> QueryValueKind.TEXT
    }
}
