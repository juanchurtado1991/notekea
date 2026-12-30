package app.notekea.chat.data

import app.notekea.chat.domain.writing.TextNotesReader
import app.notekea.core.data.jsonOrNull
import com.ghost.serialization.Ghost

/** [TextNotesReader] over the model's JSON: a note without a title or a text is left out, a reply not JSON is null. */
class GhostTextNotesReader : TextNotesReader {
    override fun readNotes(json: String): List<Pair<String, String>>? = jsonOrNull {
        Ghost
            .deserialize<TextNotesJson>(json)
            .notes
            .filter {
                it.title.isNotBlank() && it.text.isNotBlank()
            }.map {
                it.title.trim() to it.text.trim()
            }
    }
}
