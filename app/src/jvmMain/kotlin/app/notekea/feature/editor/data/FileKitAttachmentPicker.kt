package app.notekea.feature.editor.data

import app.notekea.feature.editor.domain.attachments.AttachmentPicker
import co.touchlab.kermit.Logger
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitDialogException
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.path

class FileKitAttachmentPicker : AttachmentPicker {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun pickFile(): String? = try {
        FileKit.openFilePicker()?.path
    } catch (exception: FileKitDialogException) {
        logger.w(exception) { DIALOG_FAILED_MESSAGE }
        null
    }

    companion object {
        private const val DIALOG_FAILED_MESSAGE = "The native file picker could not be opened"
        private const val LOG_TAG = "FileKitAttachmentPicker"
    }
}
