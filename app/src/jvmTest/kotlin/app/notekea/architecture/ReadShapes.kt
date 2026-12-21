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

    private val PATH_LINKS = setOf(".", "?.", "::")
    private val CALL_OPENERS = setOf("(", "{")

    /**
     * The mark a call named [call] reads by, given the [marks] its arguments hold ([marksOf]); null for none. No
     * name around the call counts: a name cannot tell a note's line from any other text.
     */
    fun heldOf(call: String, marks: List<String>): String? {
        val isTrim = call in TextReads.ALL_TRIMS

        return when {
            call in PIPE_READS && PIPE in marks -> PIPE
            isTrim && marks.any { it in BRACKETS } -> "[["
            isTrim && STAR in marks -> STAR
            else -> null
        }
    }

    /**
     * What the argument [range] holds, read by [values]: every literal's and name's value in it, wherever it is (an
     * `if`'s branch, an elvis, a call on it, a lambda); an argument's own name (`delimiter =`) is none.
     */
    fun marksOf(values: SourceValues, range: Pair<Int, Int>): List<String> {
        val tokens = values.kotlin.tokens
        val (start, to) = range
        val from = if (tokens.getOrNull(index = start + 1)?.text == "=") start + 2 else start

        return (from until to)
            .filter { at ->
                val isPathStart =
                    tokens[at].isName && tokens.getOrNull(index = at - 1)?.text !in PATH_LINKS

                tokens[at].literal != null || isPathStart
            }
            .mapNotNull { at ->
                values.valueOf(
                    from = at,
                    to = pathEnd(tokens = tokens, from = at)
                )
            }
            .flatMap { it.texts }
    }

    // `A.B.C` from [from], a literal alone: where the names joined by dots end, before a call (`A.B.repeat(2)`,
    // `A.B.let { … }`).
    private fun pathEnd(tokens: List<SourceToken>, from: Int): Int {
        var end = from + 1
        if (tokens[from].literal != null) return end
        while (isPathLink(tokens = tokens, at = end)) end += 2
        return end
    }

    private fun isPathLink(tokens: List<SourceToken>, at: Int): Boolean =
        tokens.getOrNull(index = at)?.text == "." &&
            tokens.getOrNull(index = at + 2)?.text !in CALL_OPENERS
}
