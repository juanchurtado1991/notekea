package app.notekea.feature.tree.domain.watch

import kotlinx.coroutines.flow.Flow

interface FileWatcher {
    fun watch(vaultPath: String): Flow<VaultChange>
}
