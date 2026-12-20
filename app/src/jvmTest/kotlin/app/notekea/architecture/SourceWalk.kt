package app.notekea.architecture

/** How [GrammarCopies] walks the tokens of a source ([values]): operands, lambdas, declarations. */
internal class SourceWalk(private val values: SourceValues) {
    private val tokens = values.kotlin.tokens

    // The operand that ends right before the token at [at]: `line.first()`, `MarkdownSyntax.QUOTE`, `"#"`.
    fun before(at: Int): Pair<Int, Int>? {
        var start = at

        while (start > 0) {
            val previous = tokens[start - 1]
            val text = textOf(at = start - 1)

            val isWord = previous.isName && text !in KEYWORDS
            val isPart = previous.literal != null || isWord

            start = when {
                text == ")" || text == "]" -> {
                    values.pairOf(index = start - 1).takeIf { it >= 0 } ?: return null
                }

                isPart ||
                    text in MEMBER ||
                    text == "!!" -> {
                    start - 1
                }

                else -> {
                    break
                }
            }
        }

        return (start to at).takeIf { start < at }
    }

    // The operand that starts right after the token at [at].
    fun after(at: Int): Pair<Int, Int>? {
        var end = at + 1

        while (end < tokens.size) {
            val token = tokens[end]
            val text = textOf(at = end)
            val isFirst = end == at + 1
            val isChained = !isFirst && tokens[end - 1].text in MEMBER

            end = when {
                isFirst && (token.literal != null || token.isName) -> end + 1
                isChained && token.isName -> end + 1
                !isFirst && (text in MEMBER || text == "!!") -> end + 1
                text == "(" && (isFirst || tokens[end - 1].isName) -> values.pairOf(index = end) + 1
                text == "[" && !isFirst -> values.pairOf(index = end) + 1
                else -> break
            }
        }

        return (at + 1 to end).takeIf {
            end > at + 1
        }
    }

    /** The call whose lambda the token at [at] is in: `takeWhile` for `takeWhile { it == '#' }`. */
    fun lambdaAround(at: Int): String? = lambdaOpen(at = at)?.let { lambdaName(open = it) }

    // The `{` of the lambda the token at [at] is in, through blocks of `if` and the like; null in a function's or a
    // class's own body.
    private fun lambdaOpen(at: Int): Int? {
        var index = at - 1

        while (index >= 0) {
            val text = textOf(at = index)

            if (text == "{") {
                val header = (index - 1 downTo maxOf(0, index - HEADER_TOKENS)).takeWhile {
                    textOf(it) !in BOUNDARIES
                }

                if (header.any { textOf(at = it) in DECLARING }) return null

                if (lambdaName(open = index) in LAMBDAS) return index
            }

            if (text == "(") return null
            if (text in CLOSERS) index = values.pairOf(index = index)
            index--
        }

        return null
    }

    private fun lambdaName(open: Int): String? {
        val before = tokens.getOrNull(index = open - 1) ?: return null
        if (before.isName) return before.text
        if (before.text != ")") return null

        return tokens
            .getOrNull(index = values.pairOf(index = open - 1) - 1)
            ?.takeIf { it.isName }
            ?.text
    }

    /** Whether the lambda the token at [at] is in reads the lines of a text: `lines().count { it == "---" }`. */
    fun isOverLines(at: Int): Boolean {
        val open = lambdaOpen(at = at) ?: return false

        val name = if (textOf(at = open - 1) == ")") {
            values.pairOf(index = open - 1) - 1
        } else {
            open - 1
        }

        val receiver = before(at = name - 1) ?: return false
        return holdsLines(range = receiver)
    }

    /** Whether the tokens of [range] read a text's lines: `t.lines()`, `t.lineSequence().drop(1)`. */
    fun holdsLines(range: Pair<Int, Int>): Boolean = (range.first until range.second).any {
        textOf(at = it) in LINES
    }

    /** Whether the operand [range] is a text's first character: `line.first()`, `l[0]`, `l.getOrNull(0)`. */
    fun isFirstChar(range: Pair<Int, Int>): Boolean {
        val last = range.second - 1
        if (textOf(at = last) !in CLOSERS) return false
        val open = values.pairOf(index = last)
        val inside = (open + 1 until last).map { textOf(at = it) }
        val name = textOf(at = open - 1)
        val isFirstCall = name in FIRST && inside.isEmpty()
        val isIndexZero = inside == listOf("0") && (name in INDEXED || textOf(at = open) == "[")
        return isFirstCall || isIndexZero
    }

    // Whether the comparison at [at] is its lambda's whole test: `all { it == '-' }`, not `all { it.isLetter() ||
    // it == '-' }`.
    fun isOnlyTest(at: Int): Boolean {
        val open = openerBefore(at = at) ?: return true

        return (open until values.pairOf(index = open)).none {
            textOf(at = it) == "||"
        }
    }

    // The function the token at [at] is in, else the value it sets: what a kept exception names.
    fun declarationOf(at: Int): String {
        val spans = (0 until at)
            .filter {
                textOf(at = it) in DECLARATIONS
            }
            .filter {
                at < SourceValues.statementEnd(tokens = tokens, from = it)
            }

        val declaration = spans.lastOrNull {
            textOf(at = it) == "fun"
        } ?: spans.lastOrNull() ?: return "file"

        val isFunction = textOf(at = declaration) == "fun"
        val names = (declaration + 1 until tokens.size).filter { tokens[it].isName }

        val name = if (isFunction) {
            names.firstOrNull {
                textOf(at = it + 1) == "("
            }
        } else {
            names.firstOrNull()
        }

        return name?.let { tokens[it].text } ?: "file"
    }

    // The `{` the token at [at] is inside of.
    private fun openerBefore(at: Int): Int? {
        var index = at - 1

        while (index >= 0) {
            val text = textOf(at = index)
            if (text == "{") return index
            if (text in CLOSERS) index = values.pairOf(index = index)
            index--
        }

        return null
    }

    /** A token's text as code: a literal is none, so a quoted "(" is never a bracket. */
    fun textOf(at: Int): String = tokens.getOrNull(index = at)?.let {
        it.literal?.let { "" } ?: it.text
    } ?: ""

    private companion object {
        const val HEADER_TOKENS = 40

        val MEMBER = setOf(".", "?.")
        val CLOSERS = setOf(")", "]", "}")
        val BOUNDARIES = setOf("{", "}", ";")
        val DECLARATIONS = setOf("fun", "val", "var")
        val DECLARING = setOf("fun", "class", "object", "interface", "init", "get", "set")
        val LINES = setOf("lines", "lineSequence")
        val FIRST = setOf("first", "firstOrNull")
        val INDEXED = setOf("get", "getOrNull", "elementAt")

        val KEYWORDS =
            setOf("return", "if", "else", "when", "in", "is", "val", "var", "throw", "fun")

        // The calls that take a lambda testing a text's characters or elements.
        val LAMBDAS = setOf(
            "takeWhile", "dropWhile", "trimStart", "trimEnd", "takeLastWhile", "dropLastWhile", "all", "count", "any",
            "none", "filter", "filterNot", "indexOfFirst", "indexOfLast", "find", "first", "firstOrNull", "last",
            "lastOrNull", "partition"
        )
    }
}
