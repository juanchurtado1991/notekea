package app.notekea.editor.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.writeWhole
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.data.Sha256
import app.notekea.editor.domain.FilePosters
import app.notekea.editor.domain.FilesShownHere
import co.touchlab.kermit.Logger
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.FileSystem
import okio.IOException
import okio.Path
import java.io.File

/**
 * [FilePosters] on the desktop: a PDF's first page ([pdfPage], a PNG) and a video's first frame that is not black
 * ([VideoPoster] over [videoFrame]), each made once and kept in [folder] under the file's place, size and date, so a
 * file that changes gets a new one. One the disk does not take whole is shown and not kept.
 */
internal class DesktopFilePosters(
    private val fileSystem: FileSystem,
    private val folder: Path,
    private val pdfPage: suspend (vaultPath: String, path: RelativePath) -> ByteArray?,
    private val videoFrame: suspend (file: String, seconds: Int) -> ByteArray?,
    private val dispatchers: AppDispatchers
) : FilePosters {
    private val logger = Logger.withTag(LOG_TAG)

    // One poster made at a time: a note with ten videos does not start ten FFmpegs.
    private val making = Mutex()

    override suspend fun of(vaultPath: String, path: RelativePath): ByteArray? = making.withLock {
        val file = File(vaultPath, path.value)
        if (!file.isFile) return@withLock null
        val kept = folder / nameOf(file)

        withContext(dispatchers.io) {
            if (fileSystem.exists(kept)) fileSystem.read(kept) { readByteArray() } else null
        }
            // Made to its end and kept even when who asked stopped waiting (the note was typed in): else each
            // keystroke would throw the poster away as it was ready and start FFmpeg again.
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
