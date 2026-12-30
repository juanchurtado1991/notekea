package app.notekea.tree.domain

import kotlinx.coroutines.flow.Flow

interface FileWatcher {
    fun watch(vaultPath: String): Flow<VaultChange>
}
