package app.notekea.shell.presentation.workspace

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.presentation.designsystem.images.decodedImage
import app.notekea.tree.presentation.filepreview.FilePreview

/** Reads and decodes the vault files the tree shows previews of ([FilePreview]). */
class TreeFilePreviews(
    private val vaultPath: String,
    private val attachmentStore: AttachmentStore,
    private val dispatchers: AppDispatchers
) {
    suspend fun of(file: NoteFile): FilePreview {
        if (AttachmentKind.of(file.path.name) != AttachmentKind.IMAGE) return FilePreview(file)

        val bytes = attachmentStore.read(vaultPath, file.path).valueOrNull()

        val image = bytes?.let { decodedImage(it, dispatchers.default) }

        return FilePreview(
            file,
            image,
            image == null
        )
    }
}
