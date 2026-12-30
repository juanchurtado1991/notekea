package app.notekea.feature.editor.domain.attachments

/** Fetched once when pasted and kept on disk, so showing a note never uses the network. */
interface YouTubeDetails {
    suspend fun fetch(id: String): String?

    suspend fun thumbnail(id: String): ByteArray?
}
