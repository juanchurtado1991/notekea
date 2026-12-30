package app.notekea.feature.tree.domain.watch

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/** Others hear changes through changesIn only while watch is collected, without watching the folders twice. */
class SharedFileWatcher(private val watcher: FileWatcher) : FileWatcher {
    // Only that the vault changed matters, so of several at once the last is enough.
    private val changed = MutableSharedFlow<String>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    override fun watch(vaultPath: String): Flow<VaultChange> =
        watcher.watch(vaultPath).onEach { changed.tryEmit(vaultPath) }

    fun changesIn(vaultPath: String): Flow<Unit> = changed.filter { it == vaultPath }.map { }
}
