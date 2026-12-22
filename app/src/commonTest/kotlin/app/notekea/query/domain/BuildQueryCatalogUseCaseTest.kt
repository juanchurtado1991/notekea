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
