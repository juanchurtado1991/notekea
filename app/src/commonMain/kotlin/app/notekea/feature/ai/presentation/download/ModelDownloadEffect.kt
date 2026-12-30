package app.notekea.feature.ai.presentation.download

sealed interface ModelDownloadEffect {
    data object OpenSettings : ModelDownloadEffect
}
