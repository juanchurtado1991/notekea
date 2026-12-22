package app.notekea.tree.domain

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/**
 * [watcher], whose changes others hear too ([changesIn]) without watching the vault's folders a second time: they hear
 * while someone collects [watch], as the vault's tree does as long as the vault is open.
 */
class SharedFileWatcher(private val watcher: FileWatcher) : FileWatcher {
    // The vault that changed. Only that something did matters, so of several at once the last is enough.
    private val changed = MutableSharedFlow<String>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    override fun watch(vaultPath: String): Flow<VaultChange> =
        watcher.watch(vaultPath).onEach { changed.tryEmit(vaultPath) }

    fun changesIn(vaultPath: String): Flow<Unit> = changed.filter { it == vaultPath }.map { }
}
