package app.notekea.vault.domain

import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.domain.time.DescribeElapsedTimeUseCase
import kotlin.time.Instant

/** Real vault use cases wired to the fakes, shared by the domain and ViewModel tests. */
class VaultFixture {
    val clock = FakeClock(Instant.fromEpochMilliseconds(NOW_MILLIS))
    val fileSystem = FakeVaultFileSystem()
    val folderPicker = FakeFolderPicker()
    val store = FakeRecentVaultsStore()

    val openVault = OpenVaultUseCase(
        fileSystem,
        store,
        clock
    )
    val validateFileName = ValidateFileNameUseCase()
    val createVault = CreateVaultUseCase(
        fileSystem,
        validateFileName,
        openVault
    )
    val getRecentVaults = GetRecentVaultsUseCase(
        store,
        fileSystem,
        DescribeElapsedTimeUseCase(clock)
    )
    val removeRecentVault = RemoveRecentVaultUseCase(store)
    val locateVault = LocateVaultUseCase(
        openVault,
        removeRecentVault
    )

    /** Import from a repository over this fixture's folders, [importer] standing for the sync feature. */
    fun importVault(importer: VaultImporter): ImportVaultUseCase = ImportVaultUseCase(
        fileSystem,
        validateFileName,
        importer,
        openVault
    )

    val restoreLastVault = RestoreLastVaultUseCase(store, openVault)

    fun addFolder(path: String, access: FolderAccess = FolderAccess.AVAILABLE) {
        fileSystem.folders[path] = access
    }

    fun recent(path: String): RecentVault = RecentVault(
        path,
        clock.currentTime
    )

    companion object {
        const val ARCHIVE = "/home/ana/Old/Archive"
        const val NOTES = "/home/ana/Notes"
        const val NOW_MILLIS = 1_800_000_000_000L
        const val WORK = "/home/ana/Work"
    }
}
