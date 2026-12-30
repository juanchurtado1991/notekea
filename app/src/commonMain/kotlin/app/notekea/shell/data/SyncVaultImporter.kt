package app.notekea.shell.data

import app.notekea.core.common.Outcome
import app.notekea.feature.sync.domain.RemoteAddress
import app.notekea.feature.sync.domain.SyncError
import app.notekea.feature.sync.domain.VaultSyncs
import app.notekea.feature.vault.domain.VaultError
import app.notekea.feature.vault.domain.VaultImporter

class SyncVaultImporter(private val vaultSyncs: VaultSyncs) : VaultImporter {
    override fun isAddress(remoteUrl: String): Boolean = RemoteAddress.isAddress(remoteUrl)

    override suspend fun import(
        vaultPath: String,
        remoteUrl: String,
        token: String?
    ): Outcome<Unit, VaultError> {
        val isAddress = isAddress(remoteUrl)
        if (!isAddress) return Outcome.Failure(VaultError.RepositoryBadAddress)

        val connected = vaultSyncs
            .of(vaultPath = vaultPath)
            .connect(RemoteAddress.of(remoteUrl, token))

        return when (connected) {
            is Outcome.Success -> {
                connected
            }

            is Outcome.Failure -> {
                Outcome.Failure(problemOf(connected.error, vaultPath))
            }
        }
    }

    private fun problemOf(error: SyncError, vaultPath: String): VaultError = when (error) {
        SyncError.AuthFailed -> VaultError.RepositoryRefused
        SyncError.Offline -> VaultError.RepositoryOffline
        SyncError.NotSecure -> VaultError.RepositoryNotSecure
        SyncError.BadAddress -> VaultError.RepositoryBadAddress
        SyncError.NotFound -> VaultError.RepositoryNotFound
        SyncError.Interrupted, SyncError.LeftByGit, SyncError.LinkedCopy -> VaultError.CreationFailed(vaultPath)
        is SyncError.FolderUnreadable -> VaultError.RepositoryFolderUnreadable(error.folder.value)
        is SyncError.NotesGone -> VaultError.RepositoryNotesGone
        SyncError.NoBranch -> VaultError.RepositoryNoBranch
        is SyncError.BranchTaken -> VaultError.RepositoryBranchTaken(error.current, error.taken)
        SyncError.Busy -> VaultError.RepositoryBusy
        SyncError.AnotherNotekea -> VaultError.RepositoryOpenTwice
        is SyncError.LongNames -> VaultError.RepositoryLongNames(error.names)
        is SyncError.FilesBlocked -> VaultError.RepositoryFilesBlocked(error.message)
        is SyncError.SameNames -> VaultError.RepositorySameNames(error.names)
        is SyncError.Refused -> VaultError.RepositoryFailed(error.message)
        is SyncError.Failed -> VaultError.RepositoryFailed(error.message)
    }
}
