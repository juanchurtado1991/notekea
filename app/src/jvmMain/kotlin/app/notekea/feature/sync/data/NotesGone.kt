package app.notekea.feature.sync.data

internal class NotesGone(val notes: List<String>) : IllegalStateException("${notes.size} $ARE_GONE") {
    private companion object {
        const val ARE_GONE = "synced files are no longer in the vault's folder"
    }
}
