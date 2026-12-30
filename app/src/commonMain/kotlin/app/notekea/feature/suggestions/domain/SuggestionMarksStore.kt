package app.notekea.feature.suggestions.domain

interface SuggestionMarksStore {
    suspend fun read(vaultPath: String): SuggestionMarks

    suspend fun write(vaultPath: String, marks: SuggestionMarks)
}
