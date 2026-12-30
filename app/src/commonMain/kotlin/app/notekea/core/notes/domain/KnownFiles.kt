package app.notekea.core.notes.domain

import app.notekea.core.documents.domain.DocumentFormat

object KnownFiles {
    private val SOUND_EXTENSIONS = setOf("mp3", "wav", "ogg", "m4a", "flac")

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

    fun isMedia(path: RelativePath): Boolean =
        path.extension.lowercase() in SOUND_EXTENSIONS || AttachmentKind.of(path.name) == AttachmentKind.VIDEO
}
