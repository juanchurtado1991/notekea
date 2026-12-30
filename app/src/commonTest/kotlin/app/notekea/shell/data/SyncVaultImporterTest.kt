package app.notekea.shell.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.FakeVaultSync
import app.notekea.feature.sync.domain.SyncError
import app.notekea.feature.vault.domain.VaultError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class SyncVaultImporterTest {
    private val sync = FakeVaultSync()
    private val asked = mutableListOf<String>()

    private val importer = SyncVaultImporter(
        { vaultPath ->
            asked += vaultPath
            sync
        }
    )

    private suspend fun import(url: String = URL) = importer.import(
        VAULT,
        url,
        TOKEN
    )

    @Test
    fun `the folder is connected to the repository with its token, as Settings connects one`() = runTest {
        assertEquals(
            listOf<Any>(Outcome.Success(Unit), listOf(VAULT), listOf("connect $URL $TOKEN")),
            listOf<Any>(import(), asked, sync.calls)
        )
    }

    @Test
    fun `what is no address of a repository is never asked of Git`() = runTest {
        assertEquals(
            listOf<Any>(Outcome.Failure(VaultError.RepositoryBadAddress), emptyList<String>()),
            listOf<Any>(import("github.com/ana/notes"), sync.calls)
        )
    }

    @Test
    fun `each way a repository cannot be brought is said as its own problem`() = runTest {
        val problems = listOf(
            SyncError.AuthFailed,
            SyncError.Offline,
            SyncError.BadAddress,
            SyncError.NotFound,
            SyncError.Failed("not a repository"),
            SyncError.NotSecure,
            SyncError.SameNames(listOf("Ideas.md", "ideas.md")),
            SyncError.Refused("protected branch"),
            SyncError.Busy,
            SyncError.FilesBlocked("AccessDeniedException: Plan.md"),
            SyncError.FolderUnreadable(RelativePath("Trips")),
            SyncError.NotesGone(listOf(RelativePath("Plan.md"))),
            SyncError.NoBranch,
            SyncError.BranchTaken("draft", "main"),
            SyncError.AnotherNotekea,
            SyncError.LongNames(listOf("Ideas.md"))
        ).map { error ->
            sync.connectFailure = error
            (import() as Outcome.Failure).error
        }

        assertEquals(
            listOf(
                VaultError.RepositoryRefused,
                VaultError.RepositoryOffline,
                VaultError.RepositoryBadAddress,
                VaultError.RepositoryNotFound,
                VaultError.RepositoryFailed("not a repository"),
                VaultError.RepositoryNotSecure,
                VaultError.RepositorySameNames(listOf("Ideas.md", "ideas.md")),
                VaultError.RepositoryFailed("protected branch"),
                VaultError.RepositoryBusy,
                VaultError.RepositoryFilesBlocked("AccessDeniedException: Plan.md"),
                VaultError.RepositoryFolderUnreadable("Trips"),
                VaultError.RepositoryNotesGone,
                VaultError.RepositoryNoBranch,
                VaultError.RepositoryBranchTaken("draft", "main"),
                VaultError.RepositoryOpenTwice,
                VaultError.RepositoryLongNames(listOf("Ideas.md"))
            ),
            problems
        )
    }

    private companion object {
        const val VAULT = "/home/ana/Documents/notes"
        const val URL = "https://github.com/ana/notes.git"
        const val TOKEN = "token"
    }
}
