package app.notekea.feature.vault.domain

import app.notekea.core.common.Outcome

fun interface SampleVaultSource {
    suspend fun copyTo(folder: String): Outcome<Unit, VaultError>
}
