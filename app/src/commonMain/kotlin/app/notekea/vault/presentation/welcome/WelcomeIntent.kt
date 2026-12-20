package app.notekea.vault.presentation.welcome

/** What the user did on the welcome flow. */
sealed interface WelcomeIntent {
    /** The panel of Import from a repository ([WelcomeImport]). */
    sealed interface Import : WelcomeIntent

    data class OnCreateVaultClick(val suggestedName: String) : WelcomeIntent

    data object OnErrorDismiss : WelcomeIntent

    /** Import from a repository: its panel opens. */
    data object OnImportClick : Import

    /** Cancel on the import panel: an import under way stops, else the panel closes. */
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

    /** Try the sample vault: a copy of the one Notekea ships, made in Documents and opened. */
    data object OnSampleVaultClick : WelcomeIntent

    data class OnRecentVaultClick(val path: String) : WelcomeIntent

    data class OnRemoveRecentVaultClick(val path: String) : WelcomeIntent

    data object OnSwitchVaultClick : WelcomeIntent
}
