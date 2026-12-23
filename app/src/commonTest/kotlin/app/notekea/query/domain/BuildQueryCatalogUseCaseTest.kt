package app.notekea.query.domain

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlin.test.Test
import kotlin.test.assertEquals

class BuildQueryCatalogUseCaseTest {
    @Test
    fun `two spellings of a name are one property, under the spelling most notes use`() {
        val notes = listOf("Status", "status", "status").mapIndexed { index, key ->
            note(
                "Note$index.md",
                NoteProperty(key, PropertyValue.Text("open"))
            )
        }

        assertEquals(
            listOf(
                QueryKey("status", QueryValueKind.TEXT)
            ),
            BuildQueryCatalogUseCase()(notes).keys
        )
    }

    @Test
    fun `tags written under tag are the property tags, for the catalog, a query and a board`() {
        val tags = PropertyValue.Items(listOf("recipe"))

        val notes = listOf("tags", "tags", "tag").mapIndexed { index, key ->
            note("Note$index.md", NoteProperty(key, tags))
        }

        val result = RunQueryUseCase()(
            VaultQuery(listOf(QueryFilter(QueryCondition.CONTAINS, "tags", "recipe")), columns = listOf("tags")),
            notes
        )

        assertEquals(
            listOf(listOf("tags"), List(notes.size) { tags }, emptyList(), emptyList()),
            listOf(
                BuildQueryCatalogUseCase()(notes).keys.map { it.name },
                result.rows.map { it.cells.single()?.value },
                result.unknown,
                BuildBoardUseCase()(result.rows, notes, "tags", emptyList())
                    .flatMap { it.cards }
                    .flatMap { it.properties }
            )
        )
    }

    private fun note(path: String, property: NoteProperty) = NoteEntry(
        NoteFile(RelativePath(path), null, null),
        NoteMetadata(
            emptyList(),
            emptyList(),
            null,
            emptyList(),
            listOf(property)
        )
    )
}
