package app.notekea.ai.presentation

sealed interface ModelDownloadEffect {
    data object OpenSettings : ModelDownloadEffect
}
