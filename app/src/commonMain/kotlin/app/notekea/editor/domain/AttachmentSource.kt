package app.notekea.editor.domain

/** A file to attach: content not yet in a file (a pasted image), or a file on disk (dropped or picked). */
sealed interface AttachmentSource {
    class Content(
        val name: String,
        val bytes: ByteArray
    ) : AttachmentSource

    data class File(val absolutePath: String) : AttachmentSource
}
