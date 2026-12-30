package app.notekea.feature.tree.domain.watch

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

class FakeFileWatcher : FileWatcher {
    private val changes = Channel<VaultChange>(Channel.UNLIMITED)

    suspend fun emit(change: VaultChange) {
        changes.send(change)
    }

    override fun watch(vaultPath: String): Flow<VaultChange> = changes.receiveAsFlow()
}
