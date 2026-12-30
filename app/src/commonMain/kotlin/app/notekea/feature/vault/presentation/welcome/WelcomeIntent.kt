package app.notekea.feature.vault.presentation.welcome

sealed interface WelcomeIntent {
    sealed interface Import : WelcomeIntent

    data class OnCreateVaultClick(val suggestedName: String) : WelcomeIntent

    data object OnErrorDismiss : WelcomeIntent

    data object OnImportClick : Import

    data object OnImportCancel : Import

    data object OnImportConfirm : Import

    data object OnImportLocationClick : Import

    data class OnImportNameChange(val name: String) : Import

    data class OnImportTokenChange(val token: String) : Import

    data class OnImportUrlChange(val url: String) : Import

    data class OnLocateVaultClick(val missingPath: String) : WelcomeIntent

    data object OnNewVaultCancel : WelcomeIntent

    data object OnNewVaultConfirm : WelcomeIntent

    data object OnNewVaultLocationClick : WelcomeIntent

    data class OnNewVaultNameChange(val name: String) : WelcomeIntent

    data object OnOpenFolderClick : WelcomeIntent

    data object OnSampleVaultClick : WelcomeIntent

    data class OnRecentVaultClick(val path: String) : WelcomeIntent

    data class OnRemoveRecentVaultClick(val path: String) : WelcomeIntent

    data object OnSwitchVaultClick : WelcomeIntent
}
