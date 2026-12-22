package app.notekea.shell.presentation.workspace

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.presentation.designsystem.images.decodedImage
import app.notekea.tree.presentation.filepreview.FilePreview

/** Reads and decodes the files of the vault at [vaultPath] that the tree shows beside it ([FilePreview]). */
class TreeFilePreviews(
    private val vaultPath: String,
    private val attachmentStore: AttachmentStore,
    private val dispatchers: AppDispatchers
) {
    suspend fun of(file: NoteFile): FilePreview {
        val kind = AttachmentKind.of(file.path.name)

        if (kind != AttachmentKind.IMAGE) {
            return FilePreview(file, kind)
        }

        val bytes = attachmentStore.read(vaultPath, file.path).valueOrNull()

        val image = bytes?.let { decodedImage(it, dispatchers.default) }

        return FilePreview(
            file,
            kind,
            image,
            image == null
        )
    }
}
