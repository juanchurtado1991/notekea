package app.notekea.core.documents.domain

sealed interface DocumentError {
    data class Unreadable(val message: String) : DocumentError

    data object NoText : DocumentError

    data object Missing : DocumentError
}
