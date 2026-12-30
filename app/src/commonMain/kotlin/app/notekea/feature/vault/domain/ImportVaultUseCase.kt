package app.notekea.feature.vault.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.ValidateFileNameUseCase
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class ImportVaultUseCase(
    private val vaultFileSystem: VaultFileSystem,
    private val validateFileName: ValidateFileNameUseCase,
    private val importer: VaultImporter,
    private val openVault: OpenVaultUseCase
) {
    suspend operator fun invoke(
        parentPath: String,
        name: String,
        remoteUrl: String,
        token: String?
    ): Outcome<Vault, VaultError> {
        val folderName = name.trim()
        val address = remoteUrl.trim()

        val isAddress = importer.isAddress(address)
        if (!isAddress) return Outcome.Failure(VaultError.RepositoryBadAddress)

        val isNamed = validateFileName(folderName)
        if (!isNamed) return Outcome.Failure(VaultError.InvalidName)

        // A folder that already existed is emptied again on failure, never removed.
        val existed = vaultFileSystem.access(
            path = vaultFileSystem.childPath(parentPath, folderName)
        ) != FolderAccess.MISSING

        val folder = when (
            val created = vaultFileSystem.createFolder(parentPath, folderName)
        ) {
            is Outcome.Failure -> return created
            is Outcome.Success -> created.value
        }

        val imported = try {
            importer.import(
                folder,
                address,
                token?.trim()?.takeIf { it.isNotEmpty() }
            )
        } catch (thrown: Throwable) {
            // Any throwable, not only cancellation, removes what was brought, or a half vault stays.
            withContext(NonCancellable) {
                vaultFileSystem.discardImport(folder, existed)
            }

            throw thrown
        }

        if (imported is Outcome.Failure) {
            vaultFileSystem.discardImport(folder, existed)
            return imported
        }

        return openVault(folder)
    }

    companion object {
        private const val GIT_SUFFIX = ".git"

        fun nameOf(remoteUrl: String): String = remoteUrl
            .trim()
            .trimEnd('/')
            .removeSuffix(suffix = GIT_SUFFIX)
            .substringAfterLast(delimiter = '/')
            .substringAfterLast(':')
    }
}
