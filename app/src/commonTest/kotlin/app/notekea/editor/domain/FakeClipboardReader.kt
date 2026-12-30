package app.notekea.editor.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError

class FakeClipboardReader(
    var image: ByteArray? = null,
    var text: String? = null,
    var imageError: NotesError? = null
) : ClipboardReader {
    override fun image(): Outcome<ByteArray?, NotesError> = imageError?.let {
        Outcome.Failure(it)
    } ?: Outcome.Success(image)

    override fun text(): String? = text
}
