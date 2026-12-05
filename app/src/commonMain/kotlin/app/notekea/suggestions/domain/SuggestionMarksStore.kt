package app.notekea.suggestions.domain

/** Where each vault's [SuggestionMarks] are kept. */
interface SuggestionMarksStore {
    suspend fun read(vaultPath: String): SuggestionMarks

    suspend fun write(vaultPath: String, marks: SuggestionMarks)
}
