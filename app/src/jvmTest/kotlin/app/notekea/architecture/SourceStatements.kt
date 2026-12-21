package app.notekea.architecture

/** Kotlin statements as [SourceValues] reads them: where one ends, and each `val` and what it is set to. */
internal object SourceStatements {
    val OPENERS = setOf("(", "[", "{")
    val CLOSERS = setOf(")", "]", "}")

    // `val NAME = …`, `const val NAME: Set<String> = …`: each declaration's tokens of what it is set to, up to
    // the statement's end; its `=` past a type and a getter's `get()` on its line, or opening the next.
    fun declarationsOf(tokens: List<SourceToken>): Map<String, List<Pair<Int, Int>>> {
        val found = mutableMapOf<String, List<Pair<Int, Int>>>()

        tokens.forEachIndexed { index, token ->
            val name = tokens.getOrNull(index = index + 1)?.takeIf {
                token.text == "val" && it.isName
            } ?: return@forEachIndexed

            val equals = (index + 2 until tokens.size).firstOrNull {
                val isType = tokens[it].isName || tokens[it].text in TYPE
                tokens[it].isLineStart || !isType
            }?.takeIf {
                tokens[it].text == "="
            } ?: return@forEachIndexed

            val value = equals + 1 to statementEnd(
                tokens = tokens,
                from = equals + 1
            )

            found[name.text] = found[name.text].orEmpty() + value
        }

        return found
    }

    // A type's tokens, and a getter's (`val MARK get() = "#"`).
    private val TYPE = setOf(":", "<", ">", "?", ",", ".", "(", ")")

    /** Where the statement that starts at [from] ends: a token on a line of its own past its brackets. */
    fun statementEnd(tokens: List<SourceToken>, from: Int): Int {
        var depth = 0
        var at = from

        while (at < tokens.size) {
            val text = tokens[at].literal?.let { "" } ?: tokens[at].text
            if (text in OPENERS) depth++
            if (text in CLOSERS) depth--
            if (depth < 0) return at

            val isNext =
                at > from &&
                    depth == 0 &&
                    isNewStatement(tokens = tokens, at = at)

            if (isNext) return at
            at++
        }

        return at
    }

    // A token on a line after the one before it starts another statement, unless either joins them.
    private fun isNewStatement(tokens: List<SourceToken>, at: Int): Boolean {
        val before = tokens[at - 1]
        val token = tokens[at]
        val isJoinedAfter = before.literal == null && before.text in JOINERS

        val isJoinedBefore =
            token.literal == null && (token.text in JOINERS || token.text in CONTINUING)

        return token.start > before.end &&
            !isJoinedAfter &&
            !isJoinedBefore &&
            token.isLineStart
    }

    private val CONTINUING = setOf(")", "]", "}", "{", "else", "catch", "finally", ":")
    private val JOINERS = setOf("+", "=", "(", ",", ".", "?.", "&&", "||", "->", "?:")
}
