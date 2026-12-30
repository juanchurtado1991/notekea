package app.notekea.query.presentation.viewmodel

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.query.domain.QueryPreferencesStore
import app.notekea.query.domain.VaultQuery

internal class KeptQuery : QueryPreferencesStore {
    var query = VaultQuery()

    override suspend fun read(vaultPath: String): VaultQuery = query

    override suspend fun write(vaultPath: String, query: VaultQuery) {
        this.query = query
    }
}

internal object QueryTestData {
    const val VAULT = "/vault"
    val DUNE = RelativePath("Books/Dune.md")

    fun note(path: RelativePath, rating: String) = NoteEntry(
        NoteFile(path, null, null),
        NoteMetadata.NONE.copy(properties = listOf(NoteProperty("rating", PropertyValue.Number(rating))))
    )

    fun rating(text: String) = NoteProperty("rating", PropertyValue.Number(text))

    val NOTES = listOf(note(DUNE, "5"), note(RelativePath("Books/Emma.md"), "2"))
}
