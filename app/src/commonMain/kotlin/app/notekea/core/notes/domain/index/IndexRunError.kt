package app.notekea.core.notes.domain.index

sealed interface IndexRunError {
    /** The embedding model is missing or failed: nothing more can be indexed. */
    data object Model : IndexRunError

    /** Held by another Notekea or cannot be written. */
    data object Index : IndexRunError
}
