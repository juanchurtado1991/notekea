package app.notekea.clips.data.browser

import com.ghost.serialization.Ghost
import com.ghost.serialization.types.RawJson
import com.ghost.serialization.types.RawJsonKind

/** An object of the browser's DevTools protocol, read member by member. */
internal class DevToolsData(private val members: Map<String, RawJson>) {
    fun has(name: String): Boolean = name in members

    // Not RawJson.asStringOrNull: Ghost 1.3.5's garbles the accents of a text that also has an escape.
    fun text(name: String): String? = members[name]
        ?.takeIf { it.kind() == RawJsonKind.STRING }
        ?.let { Ghost.deserialize<String>(it.bytes) }

    fun number(name: String): Int? = members[name]?.asDoubleOrNull()?.toInt()

    fun isTrue(name: String): Boolean = members[name]?.decodeToString() == true.toString()

    fun data(name: String): DevToolsData = members[name]
        ?.let { DevToolsData(Ghost.deserialize<Map<String, RawJson>>(it.bytes)) }
        ?: NOTHING

    fun list(name: String): List<DevToolsData> = members[name]
        ?.let { list -> Ghost.deserialize<List<Map<String, RawJson>>>(list.bytes).map { DevToolsData(it) } }
        .orEmpty()

    companion object {
        val NOTHING = DevToolsData(emptyMap())

        fun of(json: String): DevToolsData =
            DevToolsData(Ghost.deserialize<Map<String, RawJson>>(json.encodeToByteArray()))

        /** [members] as a JSON object; a value is text, a number, a yes or no, an object or a list of them. */
        fun written(members: Map<String, Any>): String = Ghost.serialize<Map<String, RawJson>>(
            members.mapValues { RawJson.fromString(jsonOf(it.value)) }
        )

        private fun jsonOf(value: Any): String = when (value) {
            is String -> Ghost.serialize(value)
            is Map<*, *> -> written(value.entries.associate { "${it.key}" to requireNotNull(it.value) })
            is List<*> -> value.joinToString(",", "[", "]") { jsonOf(requireNotNull(it)) }
            else -> value.toString()
        }
    }
}
