package app.notekea.ai.presentation

sealed interface ModelDownloadIntent {
    data object OnOpen : ModelDownloadIntent
}
