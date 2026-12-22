package app.notekea.vault.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase

/**
 * Creates a new vault folder named `name` inside a parent folder and opens it. Names that cannot be a folder on
 * every supported operating system are rejected up front (see [ValidateFileNameUseCase]).
 */
class CreateVaultUseCase(
    private val vaultFileSystem: VaultFileSystem,
    private val validateFileName: ValidateFileNameUseCase,
    private val openVault: OpenVaultUseCase
) {
    suspend operator fun invoke(parentPath: String, name: String): Outcome<Vault, VaultError> {
        val folderName = name.trim()

        if (!validateFileName(folderName)) {
            return Outcome.Failure(VaultError.InvalidName)
        }

        return when (
            val created = vaultFileSystem.createFolder(
                parentPath,
                folderName
            )
        ) {
            is Outcome.Failure -> created
            is Outcome.Success -> openVault(created.value)
        }
    }
}
