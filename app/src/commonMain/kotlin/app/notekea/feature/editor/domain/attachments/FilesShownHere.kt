package app.notekea.feature.editor.domain.attachments

import app.notekea.core.common.files.RelativePath
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.notes.domain.attachments.AttachmentKind

object FilesShownHere {
    fun holds(path: RelativePath): Boolean =
        isVideo(path) ||
            DocumentFormat.of(path = path) != null ||
            AttachmentKind.of(name = path.name) == AttachmentKind.CHART

    fun isVideo(path: RelativePath): Boolean = AttachmentKind.of(name = path.name) == AttachmentKind.VIDEO

    fun isPdf(path: RelativePath): Boolean = DocumentFormat.of(path = path) == DocumentFormat.PDF
}
