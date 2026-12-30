package app.notekea.feature.settings.domain.update

sealed interface UpdateError {
    data object Offline : UpdateError

    data object NoAnswer : UpdateError
}
