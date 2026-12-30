package app.notekea.feature.settings.presentation.about

sealed interface AboutIntent {
    data object OnCopyDiagnostics : AboutIntent

    data object OnOpenLicenses : AboutIntent

    data object OnReportProblem : AboutIntent
}
