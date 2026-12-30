package app.notekea.editor.domain

sealed interface AttachmentSource {
    class Content(val name: String, val bytes: ByteArray) : AttachmentSource

    data class File(val absolutePath: String) : AttachmentSource
}
