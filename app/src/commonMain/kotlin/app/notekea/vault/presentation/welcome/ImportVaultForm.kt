package app.notekea.vault.presentation.welcome

data class ImportVaultForm(
    val url: String,
    val token: String,
    val name: String,
    val parentPath: String,
    val isNamed: Boolean = false
) : WelcomePanel
