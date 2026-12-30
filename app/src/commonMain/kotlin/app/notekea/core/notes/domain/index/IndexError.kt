package app.notekea.core.notes.domain.index

sealed interface IndexError {
    data object Busy : IndexError

    data object Unavailable : IndexError
}
