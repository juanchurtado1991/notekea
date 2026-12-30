package app.notekea.editor.domain

interface AttachmentPicker {
    suspend fun pickFile(): String?
}
