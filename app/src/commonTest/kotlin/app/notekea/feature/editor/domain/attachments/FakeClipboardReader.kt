package app.notekea.feature.editor.domain.attachments

import app.notekea.core.common.Outcome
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
