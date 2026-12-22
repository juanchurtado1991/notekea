package app.notekea.tree.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.notes.domain.VaultTree
import app.notekea.tree.domain.FakeFileWatcher
import app.notekea.tree.domain.FakeNoteMetadataCache
import app.notekea.tree.domain.ObserveVaultTreeUseCase
import kotlinx.coroutines.flow.first
import okio.FileSystem

/** The vault at [vaultPath] read from the disk as the app reads it when it opens. */
suspend fun treeOnDisk(vaultPath: String, dispatchers: AppDispatchers): VaultTree {
    val observeVaultTree = ObserveVaultTreeUseCase(
        OkioNoteScanner(FileSystem.SYSTEM, dispatchers),
        OkioNoteMetadataReader(FileSystem.SYSTEM, dispatchers),
        FakeFileWatcher(),
        FakeNoteMetadataCache()
    )

    return (observeVaultTree(vaultPath).first() as Outcome.Success).value
}
