package app.notekea.feature.editor.domain.attachments

interface AttachmentPicker {
    suspend fun pickFile(): String?
}
