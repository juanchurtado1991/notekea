package app.notekea.vault.domain

import app.notekea.core.domain.Outcome

/** The sample vault Notekea ships, copied into an empty folder the person then owns. */
fun interface SampleVaultSource {
    suspend fun copyTo(folder: String): Outcome<Unit, VaultError>
}
