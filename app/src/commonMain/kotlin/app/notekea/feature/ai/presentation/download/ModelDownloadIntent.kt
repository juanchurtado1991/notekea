package app.notekea.feature.ai.presentation.download

sealed interface ModelDownloadIntent {
    data object OnOpen : ModelDownloadIntent
}
