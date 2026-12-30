package app.notekea.feature.sync.data

import app.notekea.core.common.AppDispatchers
import app.notekea.feature.sync.domain.VaultSizes
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

class OkioVaultSizes(private val fileSystem: FileSystem, private val dispatchers: AppDispatchers) : VaultSizes {
    override suspend fun bytesOf(vaultPath: String): Long = withContext(dispatchers.io) {
        sizeOf(vaultPath.toPath())
    }

    private fun sizeOf(folder: Path): Long = fileSystem
        .listOrNull(dir = folder)
        .orEmpty()
        .filterNot { it.name == GIT_FOLDER }
        .sumOf { path ->
            val metadata = fileSystem.metadataOrNull(path)

            when {
                metadata == null || metadata.symlinkTarget != null -> 0L
                metadata.isDirectory -> sizeOf(path)
                else -> metadata.size ?: 0L
            }
        }

    private companion object {
        const val GIT_FOLDER = ".git"
    }
}
