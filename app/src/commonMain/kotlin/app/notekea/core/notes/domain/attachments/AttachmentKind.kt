package app.notekea.core.notes.domain.attachments

import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath

enum class AttachmentKind {
    IMAGE,
    VIDEO,
    OTHER,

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
