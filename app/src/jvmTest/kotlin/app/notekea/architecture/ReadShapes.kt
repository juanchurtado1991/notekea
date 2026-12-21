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
     * The mark a call named [call] reads by, given its [arguments]' values; null for none. No name around the call
     * counts: a name cannot tell a note's line from any other text. A trusted separator is no mark.
     */
    fun heldOf(call: String, arguments: List<SourceValue?>): String? {
        val marks = arguments
            .filterNot { it?.isSeparator == true }
            .flatMap { it?.texts.orEmpty() }

        val isTrim = call in TextReads.ALL_TRIMS

        return when {
            call in PIPE_READS && PIPE in marks -> PIPE
            isTrim && marks.any { it in BRACKETS } -> "[["
            isTrim && STAR in marks -> STAR
            else -> null
        }
    }

    /**
     * Whether a constant [name]d so, declared in [packageName] (null: in a function, no constant) and set to a
     * literal ([isLiteral]), writes a value's own separator: outside core's [FileConstants.HOMES], its own name a
     * separator's or a delimiter's (`SEPARATOR`, `FIELD_SEPARATORS`), never another constant (`= PIPE`).
     */
    fun isTrustedSeparator(name: String, isLiteral: Boolean, packageName: String?): Boolean {
        val isNamed = name
            .split(PARTS)
            .any {
                it.lowercase().removeSuffix(suffix = "s") in SEPARATOR_WORDS
            }

        return isNamed &&
            isLiteral &&
            packageName != null &&
            packageName !in FileConstants.HOMES
    }
}
