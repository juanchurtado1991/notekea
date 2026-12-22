package app.notekea.vault.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class OpenVaultUseCaseTest {
    private val fixture = VaultFixture()

    @Test
    fun `an available folder opens with its note count and becomes the most recent vault`() = runTest {
        fixture.addFolder(VaultFixture.NOTES)
        fixture.store.recentVaults = listOf(fixture.recent(VaultFixture.WORK))

        val outcome = fixture.openVault(VaultFixture.NOTES)

        assertEquals(
            Outcome.Success(Vault.fromPath(VaultFixture.NOTES)),
            outcome
        )

        assertEquals(
            listOf(VaultFixture.NOTES, VaultFixture.WORK),
            fixture.store.recentVaults.map { it.path }
        )
    }

    @Test
    fun `reopening a vault moves it to the top without duplicating it`() = runTest {
        fixture.addFolder(VaultFixture.NOTES)

        fixture.store.recentVaults =
            listOf(
                fixture.recent(VaultFixture.WORK),
                fixture.recent(VaultFixture.NOTES)
            )

        fixture.openVault(VaultFixture.NOTES)

        assertEquals(
            listOf(VaultFixture.NOTES, VaultFixture.WORK),
            fixture.store.recentVaults.map { it.path }
        )
    }

    @Test
    fun `the recent list keeps only the most recent vaults`() = runTest {
        fixture.addFolder(VaultFixture.NOTES)

        fixture.store.recentVaults =
            (1..OpenVaultUseCase.MAX_RECENT_VAULTS).map { fixture.recent(OLD_PREFIX + it) }

        fixture.openVault(VaultFixture.NOTES)

        assertEquals(
            OpenVaultUseCase.MAX_RECENT_VAULTS,
            fixture.store.recentVaults.size
        )

        assertEquals(
            VaultFixture.NOTES,
            fixture.store.recentVaults
                .first()
                .path
        )
    }

    @Test
    fun `a missing folder fails and is not remembered`() = runTest {
        val outcome = fixture.openVault(VaultFixture.ARCHIVE)

        assertEquals(
            Outcome.Failure(
                VaultError.FolderMissing(VaultFixture.ARCHIVE)
            ),
            outcome
        )

        assertEquals(emptyList(), fixture.store.recentVaults)
    }

    @Test
    fun `an unreadable folder fails with a permission error`() = runTest {
        fixture.addFolder(VaultFixture.NOTES, FolderAccess.NOT_READABLE)

        assertEquals(
            Outcome.Failure(
                VaultError.PermissionDenied(VaultFixture.NOTES)
            ),
            fixture.openVault(VaultFixture.NOTES)
        )
    }

    companion object {
        private const val OLD_PREFIX = "/old/"
    }
}
