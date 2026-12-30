package app.notekea.feature.tree.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.feature.tree.domain.watch.FakeFileWatcher
import app.notekea.feature.tree.domain.watch.FakeNoteMetadataCache
import app.notekea.feature.tree.domain.watch.ObserveVaultTreeUseCase
import kotlinx.coroutines.flow.first
import okio.FileSystem

suspend fun treeOnDisk(vaultPath: String, dispatchers: AppDispatchers): VaultTree {
    val observeVaultTree = ObserveVaultTreeUseCase(
        OkioNoteScanner(FileSystem.SYSTEM, dispatchers),
        OkioNoteMetadataReader(FileSystem.SYSTEM, dispatchers),
        FakeFileWatcher(),
        FakeNoteMetadataCache()
    )

    return (observeVaultTree(vaultPath).first() as Outcome.Success).value
}
