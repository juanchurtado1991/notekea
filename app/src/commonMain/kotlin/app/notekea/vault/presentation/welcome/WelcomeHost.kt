package app.notekea.vault.presentation.welcome

import app.notekea.core.domain.Outcome
import app.notekea.core.presentation.ViewModelHost
import app.notekea.vault.domain.Vault
import app.notekea.vault.domain.VaultError

internal interface WelcomeHost : ViewModelHost<WelcomeState, Nothing> {
    suspend fun open(open: suspend () -> Outcome<Vault, VaultError>)
}
