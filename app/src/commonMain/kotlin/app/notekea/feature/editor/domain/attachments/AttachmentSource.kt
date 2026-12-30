package app.notekea.feature.editor.domain.attachments

sealed interface AttachmentSource {
    class Content(val name: String, val bytes: ByteArray) : AttachmentSource

    data class File(val absolutePath: String) : AttachmentSource
}
