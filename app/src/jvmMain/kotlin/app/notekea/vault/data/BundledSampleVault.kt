package app.notekea.vault.data

import app.notekea.core.data.BundledFolder
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.vault.domain.SampleVaultSource
import app.notekea.vault.domain.VaultError
import kotlinx.coroutines.withContext
import java.io.IOException
import java.nio.file.Path

/** [SampleVaultSource] from the app's own files: the build bundles the repository's Sample Vault. */
class BundledSampleVault(private val dispatchers: AppDispatchers) : SampleVaultSource {
    private val bundled = BundledFolder("/sample-vault/")

    override suspend fun copyTo(folder: String): Outcome<Unit, VaultError> = withContext(dispatchers.io) {
        try {
            bundled.copyTo(Path.of(folder))
            Outcome.Success(Unit)
        } catch (_: IOException) {
            Outcome.Failure(VaultError.CreationFailed(folder))
        }
    }
}
