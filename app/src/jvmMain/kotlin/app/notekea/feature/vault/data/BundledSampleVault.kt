package app.notekea.feature.vault.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.platform.data.BundledFolder
import app.notekea.feature.vault.domain.SampleVaultSource
import app.notekea.feature.vault.domain.VaultError
import java.io.IOException
import java.nio.file.Path
import kotlinx.coroutines.withContext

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
