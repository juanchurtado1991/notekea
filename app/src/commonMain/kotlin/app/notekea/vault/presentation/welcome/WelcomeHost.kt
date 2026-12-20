package app.notekea.vault.presentation.welcome

import app.notekea.core.domain.Outcome
import app.notekea.core.presentation.ViewModelHost
import app.notekea.vault.domain.Vault
import app.notekea.vault.domain.VaultError

/**
 * What the welcome screen's parts share with [WelcomeViewModel], besides the [ViewModelHost]: opening a vault as the
 * screen's own actions do ([open]), with the screen busy meanwhile and the recent vaults read again after.
 */
internal interface WelcomeHost : ViewModelHost<WelcomeState, Nothing> {
    suspend fun open(open: suspend () -> Outcome<Vault, VaultError>)
}
