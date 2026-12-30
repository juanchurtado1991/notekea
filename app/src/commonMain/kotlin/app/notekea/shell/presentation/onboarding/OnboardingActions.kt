package app.notekea.shell.presentation.onboarding

data class OnboardingActions(
    val onContinue: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onFinish: () -> Unit = {},
    val onOpenFolder: () -> Unit = {},
    val onCreateVault: () -> Unit = {},
    val onSampleVault: () -> Unit = {},
    val onErrorDismiss: () -> Unit = {},
    val onLocate: (missingPath: String) -> Unit = {},
    val onDownload: () -> Unit = {}
)
