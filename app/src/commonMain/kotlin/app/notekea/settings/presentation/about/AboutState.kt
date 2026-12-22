package app.notekea.settings.presentation.about

/** Whether Copy diagnostics put them on the clipboard, or could not. */
data class AboutState(
    val isDiagnosticsCopied: Boolean = false,
    val hasCopyFailed: Boolean = false
)
