package app.notekea.sync.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.sync.domain.GitRepository
import app.notekea.sync.domain.SyncSettingsStore
import app.notekea.sync.domain.TokenStore
import app.notekea.sync.domain.VaultEdits
import app.notekea.sync.domain.VaultSync
import app.notekea.sync.domain.VaultSyncs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class SyncEngines(
    private val repository: GitRepository,
    private val tokens: TokenStore,
    private val settingsStore: SyncSettingsStore,
    private val edits: VaultEdits,
    dispatchers: AppDispatchers
) : VaultSyncs {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val engines = mutableMapOf<String, VaultSync>()

    override fun of(vaultPath: String): VaultSync = engines.getOrPut(vaultPath) {
        SyncEngine(
            vaultPath,
            repository,
            tokens,
            settingsStore,
            edits,
            scope
        )
    }
}
