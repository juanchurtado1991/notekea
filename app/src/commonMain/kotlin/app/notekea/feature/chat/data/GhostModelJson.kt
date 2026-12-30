package app.notekea.feature.chat.data

import app.notekea.core.platform.data.jsonOrNull
import app.notekea.feature.chat.domain.model.ModelJson
import com.ghost.serialization.Ghost
import com.ghost.serialization.types.RawJson
import com.ghost.serialization.types.RawJsonKind

class GhostModelJson : ModelJson {
    override fun fields(json: String): Map<String, String>? {
        val from = json.indexOf('{')
        val to = json.lastIndexOf('}')
        if (from < 0 || to < from) return null

        return jsonOrNull {
            Ghost
                .deserialize<Map<String, RawJson>>(json.substring(from, to + 1).encodeToByteArray())
                .mapValues { textOf(it.value) }
        }
    }

    override fun quoted(text: String): String = Ghost.serialize(text)

    private fun textOf(value: RawJson): String = when (value.kind()) {
        RawJsonKind.ARRAY -> {
            Ghost
                .deserialize<List<RawJson>>(value.bytes)
                .joinToString("\n") { textOf(it) }
        }

        // Not RawJson's own text: with an escape, Ghost 1.3.5 reads each byte of a letter like "á" as a letter.
        RawJsonKind.STRING -> {
            Ghost.deserialize<String>(value.bytes)
        }

        else -> {
            value.decodeToString()
        }
    }
}
