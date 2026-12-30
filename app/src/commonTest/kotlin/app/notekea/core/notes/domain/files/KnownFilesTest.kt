package app.notekea.core.notes.domain.files

import app.notekea.core.common.files.RelativePath
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.notes.domain.attachments.AttachmentKind
import kotlin.test.Test
import kotlin.test.assertEquals

class KnownFilesTest {
    @Test
    fun `common files that run nothing are known, and still not drawn, played or read as documents`() {
        val files = listOf(
            "Logo.svg",
            "Beach.HEIC",
            "Beach.heif",
            "Scan.tif",
            "Scan.tiff",
            "Beach.avif",
            "Trip.avi",
            "Talk.aac",
            "Talk.opus",
            "Budget.ods",
            "Slides.odp",
            "Letter.rtf",
            "Photos.zip"
        ).map(::RelativePath)

        val shown = files.filter {
            KnownFiles.isMedia(it) ||
                DocumentFormat.of(it) != null ||
                AttachmentKind.of(it.name) != AttachmentKind.OTHER
        }

        assertEquals(files to emptyList(), files.filter(KnownFiles::holds) to shown)
    }
}
