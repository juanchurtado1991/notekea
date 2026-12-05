package app.notekea.editor.domain

import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath

/**
 * The files a click in a note opens in a tab of Notekea, as a double click in Files does: the documents it reads (a
 * PDF with its pages), the videos it plays and its charts. Any other file opens with its app.
 */
object FilesShownHere {
    fun holds(path: RelativePath): Boolean =
        isVideo(path = path) ||
            DocumentFormat.of(path = path) != null ||
            AttachmentKind.of(name = path.name) == AttachmentKind.CHART

    fun isVideo(path: RelativePath): Boolean =
        AttachmentKind.of(name = path.name) == AttachmentKind.VIDEO

    fun isPdf(path: RelativePath): Boolean = DocumentFormat.of(path = path) == DocumentFormat.PDF
}
