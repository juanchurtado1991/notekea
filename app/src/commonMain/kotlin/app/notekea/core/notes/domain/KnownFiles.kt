package app.notekea.core.notes.domain

import app.notekea.core.documents.domain.DocumentFormat

/**
 * The files Notekea knows by their type: notes, documents, pictures, sounds, videos and charts, and those it only opens
 * with their app.
 */
object KnownFiles {
    private val SOUND_EXTENSIONS = setOf("mp3", "wav", "ogg", "m4a", "flac")

    // Common files that run nothing, which Notekea neither draws, plays nor reads.
    private val ONLY_OPENED_EXTENSIONS = setOf(
        "svg",
        "heic",
        "heif",
        "tif",
        "tiff",
        "avif",
        "avi",
        "aac",
        "opus",
        "ods",
        "odp",
        "rtf",
        "zip"
    )

    fun holds(path: RelativePath): Boolean =
        path.isMarkdown ||
            isMedia(path) ||
            DocumentFormat.of(path) != null ||
            AttachmentKind.of(path.name) != AttachmentKind.OTHER ||
            path.extension.lowercase() in ONLY_OPENED_EXTENSIONS

    /** A sound or a video. */
    fun isMedia(path: RelativePath): Boolean =
        path.extension.lowercase() in SOUND_EXTENSIONS || AttachmentKind.of(path.name) == AttachmentKind.VIDEO
}
