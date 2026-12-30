package app.notekea.feature.chat.data

import app.notekea.core.platform.data.jsonOrNull
import app.notekea.feature.chat.domain.writing.TextNotesReader
import com.ghost.serialization.Ghost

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
