package app.notekea.feature.cards.data

import app.notekea.core.platform.data.jsonOrNull
import app.notekea.feature.cards.domain.making.ChoicesReader
import com.ghost.serialization.Ghost

class GhostChoicesReader : ChoicesReader {
    override fun read(json: String): List<String>? = jsonOrNull {
        Ghost.deserialize<ChoicesJson>(json).wrong
    }
}
