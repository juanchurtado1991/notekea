package app.notekea.editor.domain

/**
 * A YouTube video's title and picture, fetched once when its link is pasted; the picture is then kept on disk, so
 * showing a note never uses the network.
 */
interface YouTubeDetails {
    /** The title of the video [id], keeping its picture; null when YouTube cannot be reached or does not say. */
    suspend fun fetch(id: String): String?

    /** The picture kept for the video [id], read from disk only; null when none was kept. */
    suspend fun thumbnail(id: String): ByteArray?
}
