package app.notekea.feature.query.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.feature.query.domain.VaultQuery
import app.notekea.feature.query.domain.save.QueryPreferencesStore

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
