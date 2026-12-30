package app.notekea.feature.vault.presentation.welcome

import app.notekea.core.common.Outcome
import app.notekea.core.ui.mvi.ViewModelHost
import app.notekea.feature.vault.domain.Vault
import app.notekea.feature.vault.domain.VaultError

internal interface WelcomeHost : ViewModelHost<WelcomeState, Nothing> {
    suspend fun open(open: suspend () -> Outcome<Vault, VaultError>)
}
