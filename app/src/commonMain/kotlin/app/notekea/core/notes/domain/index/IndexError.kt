package app.notekea.core.notes.domain.index

/** Why the search index could not be used; never what the notes say. */
sealed interface IndexError {
    /** Another Notekea holds the vault's index (the vault is open twice): this one waits and retries. */
    data object Busy : IndexError

    /** A full disk, permissions, a damaged index. */
    data object Unavailable : IndexError
}
