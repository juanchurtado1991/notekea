package app.notekea.feature.sync.data

import app.notekea.core.common.AppDispatchers
import app.notekea.feature.sync.domain.GitRepository
import app.notekea.feature.sync.domain.SyncSettingsStore
import app.notekea.feature.sync.domain.TokenStore
import app.notekea.feature.sync.domain.VaultEdits
import app.notekea.feature.sync.domain.VaultSync
import app.notekea.feature.sync.domain.VaultSyncs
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
