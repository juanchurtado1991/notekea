package app.notekea.feature.settings.presentation.about.update

sealed interface UpdateIntent {
    data object OnCheck : UpdateIntent
}
