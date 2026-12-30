package app.notekea.feature.editor.domain.attachments

import app.notekea.core.common.Outcome
import app.notekea.core.notes.domain.NotesError

interface ClipboardReader {
    /**
     * Null also when the image only pictures copied text; fails if the offered image is not given or needs a missing
     * system tool.
     */
    fun image(): Outcome<ByteArray?, NotesError>

    fun text(): String?
}
