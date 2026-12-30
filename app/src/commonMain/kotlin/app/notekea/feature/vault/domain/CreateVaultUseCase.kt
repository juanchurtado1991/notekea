package app.notekea.feature.vault.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.ValidateFileNameUseCase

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
            val created = vaultFileSystem.createFolder(parentPath, folderName)
        ) {
            is Outcome.Failure -> created
            is Outcome.Success -> openVault(created.value)
        }
    }
}
