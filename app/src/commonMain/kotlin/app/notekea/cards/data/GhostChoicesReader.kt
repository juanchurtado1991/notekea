package app.notekea.cards.data

import app.notekea.cards.domain.ChoicesReader
import app.notekea.core.data.jsonOrNull
import com.ghost.serialization.Ghost

class GhostChoicesReader : ChoicesReader {
    override fun read(json: String): List<String>? = jsonOrNull {
        Ghost.deserialize<ChoicesJson>(json).wrong
    }
}
