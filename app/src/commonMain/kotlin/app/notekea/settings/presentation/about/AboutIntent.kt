package app.notekea.settings.presentation.about

sealed interface AboutIntent {
    data object OnCopyDiagnostics : AboutIntent
}
