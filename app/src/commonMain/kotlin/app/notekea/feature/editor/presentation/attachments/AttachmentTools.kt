package app.notekea.feature.editor.presentation.attachments

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.attachments.AttachmentStore
import app.notekea.core.notes.domain.files.FileOpener
import app.notekea.core.notes.domain.files.NoteScanner
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.feature.editor.domain.attachments.AttachFileUseCase
import app.notekea.feature.editor.domain.attachments.AttachmentPicker
import app.notekea.feature.editor.domain.attachments.ClipboardReader
import app.notekea.feature.editor.domain.attachments.FilePosters
import app.notekea.feature.editor.domain.attachments.VideoCompressor
import app.notekea.feature.editor.domain.attachments.YouTubeDetails

class AttachmentTools(
    val noteScanner: NoteScanner,
    val attachmentStore: AttachmentStore,
    val vaultSettingsReader: VaultSettingsReader,
    val attachFile: AttachFileUseCase,
    val fileOpener: FileOpener,
    val attachmentPicker: AttachmentPicker,
    val clipboardReader: ClipboardReader,
    val youTubeDetails: YouTubeDetails,
    val videoCompressor: VideoCompressor,
    val dispatchers: AppDispatchers,
    val filePosters: FilePosters = FilePosters { _, _ -> null },
    val validateFileName: ValidateFileNameUseCase = ValidateFileNameUseCase()
)
