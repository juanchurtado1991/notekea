package app.notekea.core.notes.domain.index

sealed interface IndexRunError {
    data object Model : IndexRunError

    data object Index : IndexRunError

    data object Damaged : IndexRunError
}
