package app.notekea.core.notes.data

/** Other fields and spacing are kept, so Obsidian's settings files are never rewritten. */
internal object JsonFields {
    private const val EMPTY_OBJECT = "{}"
    private const val NAME_END = ":"
    private const val OBJECT_START = "{"
    private const val OBJECT_END = "}"
    private const val QUOTE = "\""

    private val FIELD_ENDS = setOf(",", OBJECT_END)
    private val OPENING = setOf(OBJECT_START, "[")
    private val CLOSING = setOf(OBJECT_END, "]")
    private val TOKEN = Regex("\"(?:[^\"\\\\]|\\\\.)*\"|[{}\\[\\],:\"]|[^\\s{}\\[\\],:\"]+")

    /** Null when [json] is no whole object, as a file cut half way: written over, its other fields would be lost. */
    fun withText(json: String, name: String, value: String): String? {
        val text = json.trim().ifEmpty { EMPTY_OBJECT }
        val fields = fieldsIn(text) ?: return null
        val key = "$QUOTE${escaped(name)}$QUOTE"
        val written = "$QUOTE${escaped(value)}$QUOTE"

        fields[key]?.let { return text.replaceRange(it, written) }

        val separator = if (fields.isEmpty()) "\n  " else ",\n  "
        return text.dropLast(1).trimEnd() + separator + "$key: $written\n$OBJECT_END"
    }

    // The object's own fields, by their written name, and where each value is; those of objects inside are not its own.
    private fun fieldsIn(text: String): Map<String, IntRange>? {
        val tokens = TOKEN.findAll(text).toList()
        val fields = mutableMapOf<String, IntRange>()
        var depth = 0
        var nameEnd = 0

        tokens.forEachIndexed { index, token ->
            val isInObject = if (index == 0) token.value == OBJECT_START else depth > 0
            if (!isInObject || token.value == QUOTE) return null

            val isOwn = depth == 1
            if (isOwn && token.value == NAME_END) nameEnd = index

            if (isOwn && token.value in FIELD_ENDS && nameEnd > 0) {
                val name = tokens[nameEnd - 1].value
                val isField = name.startsWith(QUOTE) && nameEnd < index - 1
                if (!isField) return null

                fields[name] = tokens[nameEnd + 1].range.first..tokens[index - 1].range.last
                nameEnd = 0
            }

            if (token.value in OPENING) depth++
            if (token.value in CLOSING) depth--
        }

        return fields.takeIf { depth == 0 }
    }

    private fun escaped(text: String): String = text
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
}
