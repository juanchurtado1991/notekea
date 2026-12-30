package app.notekea.feature.vault.domain

import app.notekea.core.common.Outcome

interface VaultImporter {
    fun isAddress(remoteUrl: String): Boolean

    suspend fun import(
        vaultPath: String,
        remoteUrl: String,
        token: String?
    ): Outcome<Unit, VaultError>
}
