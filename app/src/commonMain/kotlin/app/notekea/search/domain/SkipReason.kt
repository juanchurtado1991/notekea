package app.notekea.search.domain

/** Why a note is not in the index. */
enum class SkipReason {
    /** Larger than [IndexVaultUseCase.MAX_NOTE_BYTES]. */
    TOO_LARGE,

    /** It could not be read (permissions, a file in use). */
    UNREADABLE,

    /** Every chunk was longer than the embedding model reads. */
    TOO_LONG,

    /** An unexpected failure on this note; the run goes on with the others. */
    FAILED
}
