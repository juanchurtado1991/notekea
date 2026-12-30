package app.notekea.feature.vault.domain

import app.notekea.core.common.Outcome
import kotlinx.coroutines.CompletableDeferred

class FakeVaultImporter : VaultImporter {
    val imported = mutableListOf<List<String?>>()
    var failure: VaultError? = null
    var crash: Throwable? = null

    var gate: CompletableDeferred<Unit>? = null

    override fun isAddress(remoteUrl: String): Boolean = remoteUrl.startsWith("https://")

    override suspend fun import(
        vaultPath: String,
        remoteUrl: String,
        token: String?
    ): Outcome<Unit, VaultError> {
        imported += listOf(vaultPath, remoteUrl, token)
        gate?.await()
        crash?.let { throw it }

        return failure?.let { Outcome.Failure(it) } ?: Outcome.Success(Unit)
    }
}
