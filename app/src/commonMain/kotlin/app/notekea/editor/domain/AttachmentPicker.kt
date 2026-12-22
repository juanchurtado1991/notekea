package app.notekea.editor.domain

interface AttachmentPicker {
    /** The chosen file's path, or null when the user cancels. */
    suspend fun pickFile(): String?
}
