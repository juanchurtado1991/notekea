package app.notekea.vault.presentation.welcome

/** The "Import from a repository" panel's fields; [name] follows the address until the person types one ([isNamed]). */
data class ImportVaultForm(
    val url: String,
    val token: String,
    val name: String,
    val parentPath: String,
    val isNamed: Boolean = false
) : WelcomePanel
