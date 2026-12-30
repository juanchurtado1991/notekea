package app.notekea.core.notes.domain.index

sealed interface IndexError {
    data object Busy : IndexError

    /** Trying again gives the same: the index has to be made again. */
    data object Damaged : IndexError

    data object Unavailable : IndexError
}
