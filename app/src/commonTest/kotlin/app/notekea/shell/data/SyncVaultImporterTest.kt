package app.notekea.shell.data

import app.notekea.core.domain.Outcome
import app.notekea.sync.domain.FakeVaultSync
import app.notekea.sync.domain.SyncError
import app.notekea.vault.domain.VaultError
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A vault brought from a repository through the sync feature (the developer's request of 2026-11-14). */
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
            listOf<Any>(
                Outcome.Failure(VaultError.RepositoryBadAddress),
                emptyList<String>()
            ),
            listOf<Any>(import("github.com/ana/notes"), sync.calls)
        )
    }

    @Test
    fun `each way a repository cannot be brought is said as its own problem`() = runTest {
        val problems = listOf(
            SyncError.AuthFailed,
            SyncError.Offline,
            SyncError.BadAddress,
            SyncError.Failed("not a repository")
        ).map { error ->
            sync.connectFailure = error
            (import() as Outcome.Failure).error
        }

        assertEquals(
            listOf(
                VaultError.RepositoryRefused,
                VaultError.RepositoryOffline,
                VaultError.RepositoryBadAddress,
                VaultError.RepositoryFailed("not a repository")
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
