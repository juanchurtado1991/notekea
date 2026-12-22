package app.notekea.core.notes.domain

/** An image Notekea draws, a video played in place, or any other file as a chip. [of] tells by extension. */
enum class AttachmentKind {
    IMAGE,
    VIDEO,
    OTHER,

    /** A JSON Canvas chart, drawn in place and opened in its editor. */
    CHART;

    companion object {
        private const val EXTENSION_MARK = "."
        private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "bmp")
        private val VIDEO_EXTENSIONS = setOf("mp4", "m4v", "mov", "webm", "mkv", "ogv")
        private val CHART_EXTENSION = ChartFile.EXTENSION.removePrefix(EXTENSION_MARK)

        fun of(name: String): AttachmentKind {
            return when (RelativePath.extensionOf(name).lowercase()) {
                in IMAGE_EXTENSIONS -> IMAGE
                in VIDEO_EXTENSIONS -> VIDEO
                CHART_EXTENSION -> CHART
                else -> OTHER
            }
        }
    }
}
