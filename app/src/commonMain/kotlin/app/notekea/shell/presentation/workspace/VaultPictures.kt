package app.notekea.shell.presentation.workspace

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.images.decodedImage
import app.notekea.core.presentation.designsystem.images.scaledToCover
import app.notekea.tree.presentation.filepreview.FilePreview
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** The vault's pictures at the size shown, [AT_ONCE] read at a time: a photo decoded whole takes tens of megabytes. */
internal class VaultPictures(
    private val vaultPath: String,
    private val attachmentStore: AttachmentStore,
    private val dispatchers: AppDispatchers
) {
    private val reading = Semaphore(AT_ONCE)

    /** The picture [file] for its own tab. */
    suspend fun preview(file: NoteFile): FilePreview = read(file.path) {
        FilePreview(file, it.scaledToCover(PREVIEW_PIXELS, 0), size = IntSize(it.width, it.height))
    } ?: FilePreview(file, isUnreadable = true)

    /** The picture at [path] for a card of [size]. */
    suspend fun cover(path: RelativePath, size: IntSize): ImageBitmap? = read(path) {
        it.scaledToCover(size.width, size.height)
    }

    private suspend fun <T> read(
        path: RelativePath,
        shown: (ImageBitmap) -> T
    ): T? = reading.withPermit {
        val bytes = attachmentStore.read(vaultPath, path).valueOrNull()
        val whole = bytes?.let { decodedImage(it, dispatchers.default) }
        whole?.let { withContext(dispatchers.default) { shown(it) } }
    }

    companion object {
        /** The widest a file's tab draws its picture, on a screen of three pixels a point. */
        const val PREVIEW_PIXELS = 1_920
        const val AT_ONCE = 2
    }
}
