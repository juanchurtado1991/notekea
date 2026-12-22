package app.notekea.vault.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.ElapsedTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days

/** Covers the use cases that read or edit the recent list: get, remove, locate, restore, pick and suggest. */
class RecentVaultUseCasesTest {
    private val fixture = VaultFixture()

    @Test
    fun `recent vaults are described and missing folders are flagged`() = runTest {
        fixture.addFolder(VaultFixture.NOTES)

        fixture.store.recentVaults = listOf(
            RecentVault(
                VaultFixture.NOTES,
                fixture.clock.currentTime - 2.days
            ),
            fixture.recent(VaultFixture.ARCHIVE)
        )

        assertEquals(
            listOf(
                RecentVaultStatus(
                    Vault.fromPath(VaultFixture.NOTES),
                    ElapsedTime.Days(2),
                    false
                ),
                RecentVaultStatus(
                    Vault.fromPath(VaultFixture.ARCHIVE),
                    ElapsedTime.JustNow,
                    true
                )
            ),
            fixture.getRecentVaults()
        )
    }

    @Test
    fun `removing a recent vault keeps the others in order`() = runTest {
        fixture.store.recentVaults =
            listOf(VaultFixture.NOTES, VaultFixture.ARCHIVE, VaultFixture.WORK).map {
                fixture.recent(it)
            }

        fixture.removeRecentVault(VaultFixture.ARCHIVE)

        assertEquals(
            listOf(VaultFixture.NOTES, VaultFixture.WORK),
            fixture.store.recentVaults.map { it.path }
        )
    }

    @Test
    fun `locating a missing vault opens the new folder and forgets the old one`() = runTest {
        fixture.addFolder(VaultFixture.WORK)
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.ARCHIVE))

        val outcome = fixture.locateVault(
            VaultFixture.ARCHIVE,
            VaultFixture.WORK
        )

        assertEquals(
            true,
            outcome is Outcome.Success
        )

        assertEquals(
            listOf(VaultFixture.WORK),
            fixture.store.recentVaults.map { it.path }
        )
    }

    @Test
    fun `a failed locate keeps the old entry`() = runTest {
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.ARCHIVE))

        fixture.locateVault(VaultFixture.ARCHIVE, VaultFixture.WORK)

        assertEquals(
            listOf(VaultFixture.ARCHIVE),
            fixture.store.recentVaults.map { it.path }
        )
    }

    @Test
    fun `locating a vault at the same path keeps it`() = runTest {
        fixture.addFolder(VaultFixture.NOTES)
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.NOTES))

        fixture.locateVault(VaultFixture.NOTES, VaultFixture.NOTES)

        assertEquals(
            listOf(VaultFixture.NOTES),
            fixture.store.recentVaults.map { it.path }
        )
    }

    @Test
    fun `the last vault is restored when it can be opened`() = runTest {
        fixture.addFolder(VaultFixture.NOTES)
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.NOTES))

        assertEquals(
            Vault.fromPath(VaultFixture.NOTES),
            fixture.restoreLastVault()
        )
    }

    @Test
    fun `nothing is restored without recents or when the last folder is gone`() = runTest {
        assertNull(fixture.restoreLastVault())
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.ARCHIVE))
        assertNull(fixture.restoreLastVault())
    }
}
