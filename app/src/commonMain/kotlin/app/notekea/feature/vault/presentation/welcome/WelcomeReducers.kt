package app.notekea.feature.vault.presentation.welcome

import app.notekea.core.common.Outcome
import app.notekea.feature.vault.domain.Vault
import app.notekea.feature.vault.domain.VaultError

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
