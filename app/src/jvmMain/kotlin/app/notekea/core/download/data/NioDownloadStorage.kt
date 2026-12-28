package app.notekea.core.download.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.download.domain.DownloadStorage
import app.notekea.core.platform.data.Sha256
import co.touchlab.kermit.Logger
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** [DownloadStorage] on the files of [folderOnDisk], with the SHA-256 of the JDK. */
class NioDownloadStorage(
    private val folderOnDisk: DownloadFolder,
    private val dispatchers: AppDispatchers
) : DownloadStorage {
    private val logger = Logger.withTag(LOG_TAG)

    override val folder: String get() = folderOnDisk.root.toString()

    // File.length is 0 for a file missing or unreadable, where Files.size throws.
    override suspend fun isInstalled(file: DownloadFile): Boolean = withContext(dispatchers.io) {
        folderOnDisk.installed(file).toFile().length() == file.sizeBytes
    }

    override suspend fun partialBytes(file: DownloadFile): Long = withContext(dispatchers.io) {
        folderOnDisk.partial(file).toFile().length()
    }

    override suspend fun freeBytes(): Outcome<Long, DownloadError> = withContext(dispatchers.io) {
        try {
            Files.createDirectories(folderOnDisk.root)
            Outcome.Success(Files.getFileStore(folderOnDisk.root).usableSpace)
        } catch (exception: IOException) {
            logger.w(exception) { "The downloads folder cannot be written" }
            Outcome.Failure(DownloadError.Storage)
        }
    }

    override suspend fun verifyAndInstall(file: DownloadFile): Outcome<Unit, DownloadError> = withContext(
        dispatchers.io
    ) {
        val partial = folderOnDisk.partial(file)

        try {
            if (sha256Of(file = file) != file.sha256) {
                logger.w { "Checksum mismatch for ${file.fileName}; deleted" }
                Files.deleteIfExists(partial)
                Outcome.Failure(DownloadError.ChecksumMismatch)
            } else {
                Files.move(
                    partial,
                    folderOnDisk.installed(file),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )

                Outcome.Success(Unit)
            }
        } catch (exception: IOException) {
            logger.w(exception) { "Could not install ${file.fileName}" }
            Outcome.Failure(DownloadError.Storage)
        }
    }

    override suspend fun delete(file: DownloadFile): Outcome<Unit, DownloadError> = withContext(dispatchers.io) {
        try {
            Files.deleteIfExists(folderOnDisk.installed(file))
            Files.deleteIfExists(folderOnDisk.partial(file))
            Outcome.Success(Unit)
        } catch (exception: IOException) {
            logger.w(exception) { "Could not delete ${file.fileName}" }
            Outcome.Failure(DownloadError.Storage)
        }
    }

    private suspend fun sha256Of(file: DownloadFile): String {
        val digest = Sha256.digest()
        val buffer = ByteArray(BUFFER_BYTES)

        Files.newInputStream(folderOnDisk.partial(file)).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                currentCoroutineContext().ensureActive()
                digest.update(buffer, 0, read)
            }
        }

        return Sha256.hexOf(digest.digest())
    }

    private companion object {
        const val BUFFER_BYTES = 1 shl 20
        const val LOG_TAG = "NioDownloadStorage"
    }
}
