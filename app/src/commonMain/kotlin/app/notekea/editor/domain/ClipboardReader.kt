package app.notekea.editor.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError

/** What the system clipboard holds, read when the user pastes into a note. */
interface ClipboardReader {
    /**
     * A copied image as PNG bytes, or null when there is none or it only pictures the copied text ([PicturedText]);
     * fails when the clipboard offers an image it does not give, or one that needs a missing system tool.
     */
    fun image(): Outcome<ByteArray?, NotesError>

    fun text(): String?
}
