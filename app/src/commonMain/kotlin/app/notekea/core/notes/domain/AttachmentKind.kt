package app.notekea.core.notes.domain

import app.notekea.core.domain.StringPatterns

/**
 * An image Notekea draws, a video played in place, a note shown in place, or any other file as a chip opened with the
 * system's app. [of] tells by extension.
 */
enum class AttachmentKind {
    IMAGE,
    VIDEO,
    OTHER,

    NOTE,

    /** Shown as its card and opened in the browser. */
    YOUTUBE,

    /** A JSON Canvas chart, drawn in place and opened in its editor. */
    CHART;

    companion object {
        private const val EXTENSION_MARK = "."
        private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "bmp")
        private val VIDEO_EXTENSIONS = setOf("mp4", "m4v", "mov", "webm", "mkv", "ogv")
        private val CHART_EXTENSION = ChartFile.EXTENSION.removePrefix(EXTENSION_MARK)

        fun of(name: String): AttachmentKind {
            val extension = name.substringAfterLast(
                EXTENSION_MARK,
                StringPatterns.EMPTY
            )

            return when (extension.lowercase()) {
                in IMAGE_EXTENSIONS -> IMAGE
                in VIDEO_EXTENSIONS -> VIDEO
                CHART_EXTENSION -> CHART
                else -> OTHER
            }
        }
    }
}
