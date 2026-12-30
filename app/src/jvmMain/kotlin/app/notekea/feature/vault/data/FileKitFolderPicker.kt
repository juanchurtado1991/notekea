package app.notekea.feature.vault.data

import app.notekea.feature.vault.domain.FolderPicker
import co.touchlab.kermit.Logger
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogException
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.path

class FileKitFolderPicker : FolderPicker {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun pickFolder(initialPath: String?): String? = try {
        FileKit.openDirectoryPicker(initialPath?.let { PlatformFile(it) })?.path
    } catch (exception: FileKitDialogException) {
        logger.w(exception) { DIALOG_FAILED_MESSAGE }
        null
    }

    companion object {
        private const val DIALOG_FAILED_MESSAGE = "The native folder picker could not be opened"
        private const val LOG_TAG = "FileKitFolderPicker"
    }
}
