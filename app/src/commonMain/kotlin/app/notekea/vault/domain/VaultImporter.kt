package app.notekea.vault.domain

import app.notekea.core.domain.Outcome

interface VaultImporter {
    fun isAddress(remoteUrl: String): Boolean

    suspend fun import(
        vaultPath: String,
        remoteUrl: String,
        token: String?
    ): Outcome<Unit, VaultError>
}
