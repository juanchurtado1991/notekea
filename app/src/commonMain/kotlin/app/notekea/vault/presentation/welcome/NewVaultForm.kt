package app.notekea.vault.presentation.welcome

data class NewVaultForm(
    val name: String,
    val parentPath: String
) : WelcomePanel
