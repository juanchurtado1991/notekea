package app.notekea.core.notes.domain

import app.notekea.core.documents.domain.DocumentFormat

/** The files Notekea knows by their type: notes, documents, pictures, sounds, videos and charts. */
object KnownFiles {
    private val SOUND_EXTENSIONS = setOf("mp3", "wav", "ogg", "m4a", "flac")

    fun holds(path: RelativePath): Boolean =
        path.isMarkdown ||
            isMedia(path) ||
            DocumentFormat.of(path) != null ||
            AttachmentKind.of(path.name) != AttachmentKind.OTHER

    /** A sound or a video. */
    fun isMedia(path: RelativePath): Boolean =
        path.extension.lowercase() in SOUND_EXTENSIONS || AttachmentKind.of(path.name) == AttachmentKind.VIDEO
}
