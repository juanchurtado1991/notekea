package app.notekea.vault.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CreateVaultUseCaseTest {
    private val fixture = VaultFixture()

    @Test
    fun `a new vault is created with the trimmed name and opened`() = runTest {
        val outcome = fixture.createVault(
            FakeVaultFileSystem.DEFAULT_PARENT,
            "  My Notes "
        )

        val expectedPath = FakeVaultFileSystem.DEFAULT_PARENT + FakeVaultFileSystem.SEPARATOR + NAME

        assertEquals(
            Outcome.Success(Vault.fromPath(expectedPath)),
            outcome
        )

        assertEquals(
            listOf(expectedPath),
            fixture.store.recentVaults.map { it.path }
        )
    }

    @Test
    fun `names that cannot be a folder everywhere are rejected before touching the disk`() = runTest {
        listOf("   ", "a/b").forEach { name ->
            assertEquals(
                Outcome.Failure(VaultError.InvalidName),
                fixture.createVault(
                    FakeVaultFileSystem.DEFAULT_PARENT,
                    name
                ),
                name
            )
        }

        assertEquals(emptyMap(), fixture.fileSystem.folders)
    }

    @Test
    fun `a folder error is returned as is`() = runTest {
        val error = VaultError.FolderAlreadyExists(VaultFixture.NOTES)
        fixture.fileSystem.createFailure = error

        assertEquals(
            Outcome.Failure(error),
            fixture.createVault(
                FakeVaultFileSystem.DEFAULT_PARENT,
                NAME
            )
        )
    }

    companion object {
        private const val NAME = "My Notes"
    }
}
