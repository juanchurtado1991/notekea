package app.notekea.vault.presentation.welcome

import app.notekea.core.domain.Outcome
import app.notekea.vault.domain.Vault
import app.notekea.vault.domain.VaultError

internal fun reduceOpenOutcome(
    state: WelcomeState,
    outcome: Outcome<Vault, VaultError>
): WelcomeState = when (outcome) {
    is Outcome.Failure -> {
        state.copy(isBusy = false, error = outcome.error)
    }

    is Outcome.Success -> {
        state.copy(
            isBusy = false,
            openedVault = outcome.value,
            panel = null,
            error = null
        )
    }
}
