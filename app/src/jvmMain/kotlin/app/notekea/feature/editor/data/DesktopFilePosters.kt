package app.notekea.feature.editor.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.platform.data.writeWhole
import app.notekea.core.platform.data.Sha256
import app.notekea.feature.editor.domain.attachments.FilePosters
import app.notekea.feature.editor.domain.attachments.FilesShownHere
import co.touchlab.kermit.Logger
import java.io.File
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.FileSystem
import okio.IOException
import okio.Path

internal class DesktopFilePosters(
    private val fileSystem: FileSystem,
    private val folder: Path,
    private val pdfPage: suspend (vaultPath: String, path: RelativePath) -> ByteArray?,
    private val videoFrame: suspend (file: String, seconds: Int) -> ByteArray?,
    private val dispatchers: AppDispatchers
) : FilePosters {
    private val logger = Logger.withTag(LOG_TAG)

    private val making = Mutex()

    override suspend fun of(vaultPath: String, path: RelativePath): ByteArray? = making.withLock {
        val file = File(vaultPath, path.value)
        if (!file.isFile) return@withLock null
        val kept = folder / nameOf(file)

        withContext(dispatchers.io) {
            if (fileSystem.exists(kept)) fileSystem.read(kept) { readByteArray() } else null
        }
            // Finished even if the caller stops waiting, else each keystroke would discard the poster and restart
            // FFmpeg.
            ?: withContext(NonCancellable) {
                made(vaultPath, path, file)?.also { keep(kept, it) }
            }
    }

    private suspend fun keep(kept: Path, poster: ByteArray) = withContext(dispatchers.io) {
        try {
            fileSystem.createDirectories(folder)
            fileSystem.writeWhole(kept, Buffer().write(poster))
        } catch (exception: IOException) {
            logger.w(exception) { NOT_KEPT_MESSAGE }
        }
    }

    private suspend fun made(vaultPath: String, path: RelativePath, file: File): ByteArray? = when {
        FilesShownHere.isPdf(path) -> {
            pdfPage(vaultPath, path)
        }

        FilesShownHere.isVideo(path) -> {
            VideoPoster({ videoFrame(file.absolutePath, it) }).pick()
        }

        else -> {
            null
        }
    }

    private fun nameOf(file: File): String {
        val key = "${file.absolutePath}|${file.length()}|${file.lastModified()}"

        val digest = Sha256.hexOf(Sha256.of(key.toByteArray()))

        return "$digest$PNG"
    }

    private companion object {
        const val LOG_TAG = "DesktopFilePosters"
        const val NOT_KEPT_MESSAGE = "A picture could not be kept"
        const val PNG = ".png"
    }
}
