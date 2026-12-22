package app.notekea.vault.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.CompletableDeferred

/** Brings any https repository, unless told to fail, to throw or to wait. */
class FakeVaultImporter : VaultImporter {
    /** Each import asked: its vault's path, its address and its token. */
    val imported = mutableListOf<List<String?>>()
    var failure: VaultError? = null
    var crash: Throwable? = null

    /** Holds an import open until it completes, to cancel it half way. */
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
