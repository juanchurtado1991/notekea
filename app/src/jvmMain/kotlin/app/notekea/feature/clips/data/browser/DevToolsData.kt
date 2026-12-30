package app.notekea.feature.clips.data.browser

import com.ghost.serialization.Ghost
import com.ghost.serialization.types.RawJson
import com.ghost.serialization.types.RawJsonKind

internal class DevToolsData(private val members: Map<String, RawJson>) {
    fun has(name: String): Boolean = name in members

    // Not RawJson.asStringOrNull: Ghost 1.3.5 garbles accents in a text that also has an escape.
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

        fun of(json: ByteArray): DevToolsData = DevToolsData(Ghost.deserialize<Map<String, RawJson>>(json))

        fun written(members: Map<String, Any>): String = buildString { write(members) }

        // One shared builder at every depth: a whole page goes in one, and nested strings would copy it.
        private fun StringBuilder.write(value: Any?) {
            when (value) {
                is String -> append(Ghost.serialize(value))

                is Map<*, *> -> writeAll(value.entries, '{', '}') { (name, member) ->
                    write(name)
                    append(':')
                    write(member)
                }

                is List<*> -> writeAll(value, '[', ']') { write(it) }

                else -> append(value)
            }
        }

        private fun <T> StringBuilder.writeAll(all: Collection<T>, opening: Char, closing: Char, one: (T) -> Unit) {
            append(opening)

            all.forEachIndexed { index, item ->
                if (index > 0) append(',')
                one(item)
            }

            append(closing)
        }
    }
}
