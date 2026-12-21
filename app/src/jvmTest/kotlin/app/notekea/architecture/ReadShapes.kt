package app.notekea.architecture

/**
 * The marks [GrammarCopies] finds by the call that is given them, whatever the call is on: a pipe a text is cut or
 * searched at (a table's cell, a link's alias), and a star or a link's bracket a text is trimmed of.
 */
internal object ReadShapes {
    private const val PIPE = "|"
    private const val STAR = "*"
    private val BRACKETS = listOf("[", "]")

    private val PIPE_READS = setOf(
        "split", "splitToSequence", "substringBefore", "substringAfter", "substringBeforeLast", "substringAfterLast",
        "indexOf", "lastIndexOf", "contains"
    )

    // A constant named so writes a value's own separator, not Markdown's pipe: `id.split(SEPARATOR)`.
    private val SEPARATOR_WORDS = listOf("separator", "delimiter")
    private val PARTS = Regex(pattern = "(?<=[a-z0-9])(?=[A-Z])|_")

    /**
     * The mark a call named [call] reads by, given its [arguments] (each one's values and the names written in it);
     * null for none. No name around the call counts: a name cannot tell a note's line from any other text.
     */
    fun heldOf(call: String, arguments: List<Pair<List<String>, List<String>>>): String? {
        val marks = arguments
            .filterNot { (_, names) ->
                names.any { isSeparatorName(name = it) }
            }
            .flatMap { (texts, _) -> texts }

        val isTrim = call in TextReads.ALL_TRIMS

        return when {
            call in PIPE_READS && PIPE in marks -> PIPE
            isTrim && marks.any { it in BRACKETS } -> "[["
            isTrim && STAR in marks -> STAR
            else -> null
        }
    }

    // A separator's or a delimiter's name, a camelCase or underscore word of it: `SEPARATOR`, `FIELD_SEPARATOR`.
    private fun isSeparatorName(name: String): Boolean = name
        .split(PARTS)
        .any {
            it.lowercase() in SEPARATOR_WORDS
        }
}
