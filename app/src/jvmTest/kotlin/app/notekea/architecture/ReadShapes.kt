package app.notekea.architecture

internal object ReadShapes {
    private const val PIPE = "|"
    private const val STAR = "*"
    private val BRACKETS = listOf("[", "]")

    private val PIPE_READS = setOf(
        "split",
        "splitToSequence",
        "substringBefore",
        "substringAfter",
        "substringBeforeLast",
        "substringAfterLast",
        "indexOf",
        "lastIndexOf",
        "contains"
    )

    private val PATH_LINKS = setOf(".", "?.", "::")
    private val CALL_OPENERS = setOf("(", "{")

    fun heldOf(call: String, marks: List<String>): String? {
        val isTrim = call in TextReads.ALL_TRIMS

        return when {
            call in PIPE_READS && PIPE in marks -> PIPE
            isTrim && marks.any { it in BRACKETS } -> "[["
            isTrim && STAR in marks -> STAR
            else -> null
        }
    }

    fun marksOf(values: SourceValues, range: Pair<Int, Int>): List<String> {
        val tokens = values.kotlin.tokens
        val (start, to) = range
        val from = if (tokens.getOrNull(index = start + 1)?.text == "=") start + 2 else start

        return (from until to)
            .filter { at ->
                val isPathStart = tokens[at].isName && tokens.getOrNull(index = at - 1)?.text !in PATH_LINKS

                tokens[at].literal != null || isPathStart
            }.mapNotNull { at ->
                values.valueOf(at, pathEnd(tokens, at))
            }.flatMap { it.texts }
    }

    private fun pathEnd(tokens: List<SourceToken>, from: Int): Int {
        var end = from + 1
        if (tokens[from].literal != null) return end
        while (isPathLink(tokens, end)) end += 2
        return end
    }

    private fun isPathLink(tokens: List<SourceToken>, at: Int): Boolean = tokens.getOrNull(index = at)?.text == "." &&
        tokens.getOrNull(index = at + 2)?.text !in CALL_OPENERS
}
