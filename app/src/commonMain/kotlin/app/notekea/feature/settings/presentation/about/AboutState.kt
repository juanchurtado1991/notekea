package app.notekea.feature.settings.presentation.about

data class AboutState(
    val isDiagnosticsCopied: Boolean = false,
    val hasCopyFailed: Boolean = false,
    val hasLicensesFailed: Boolean = false,
    val isReportCopied: Boolean = false,
    val hasReportCopyFailed: Boolean = false
)
