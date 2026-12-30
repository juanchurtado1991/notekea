package app.notekea.vault.domain

import app.notekea.core.domain.Outcome

fun interface SampleVaultSource {
    suspend fun copyTo(folder: String): Outcome<Unit, VaultError>
}
