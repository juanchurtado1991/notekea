package app.notekea.architecture

/**
 * The operands and brackets of a Kotlin file's tokens, as [GrammarCopies] reads them: what stands before or after an
 * operator, the bracket a token is in, a `when` branch's end, and the scopes whose calls read a text with no receiver.
 */
internal class TokenOperands(private val values: SourceValues) {
    private val tokens = values.kotlin.tokens

    /** The innermost bracket each token is in, by its index; -1 at the file's top. */
    val openers = openersOf()

    fun textOf(at: Int): String = tokens.getOrNull(index = at)?.let {
        it.literal?.let { "" } ?: it.text
    } ?: ""

    // `for (x in xs)` is a loop, not a test.
    fun isLoop(at: Int): Boolean = openers[at] > 0 && textOf(at = openers[at] - 1) == "for"

    // The operand that ends right before the token at [at]: `line.first()`, `MarkdownSyntax.QUOTE`, `"#"`.
    fun before(at: Int): Pair<Int, Int>? {
        var start = at

        while (start > 0) {
            val previous = tokens[start - 1]
            val text = textOf(at = start - 1)
            val isPart = previous.literal != null || (previous.isName && text !in KEYWORDS)

            val isLineBreak =
                tokens[start].isLineStart &&
                    text !in MEMBER &&
                    textOf(at = start) !in MEMBER

            if (isLineBreak && start < at) break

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
                isFirst && (token.literal != null || (token.isName && text !in KEYWORDS)) -> end + 1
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

    fun branchEnd(from: Int, end: Int): Int {
        if (textOf(at = from) == "{") return values.pairOf(index = from) + 1
        var at = from

        while (at < end) {
            val isNextBranch = (at > from && tokens[at].isLineStart) || textOf(at = at) == ";"
            if (isNextBranch) return if (textOf(at = at) == ";") at + 1 else at
            at = if (textOf(at = at) in OPENERS) values.pairOf(index = at) + 1 else at + 1
        }

        return at
    }

    /**
     * The names of values written in [range], its templates' too; a named argument's own name, a called function's
     * and `this` left out: `delimiter = ALIAS` is `ALIAS`, `reader.readLine()` is `reader`, `"$line"` is `line`.
     */
    fun namesIn(range: Pair<Int, Int>): List<String> {
        val from = if (textOf(at = range.first + 1) == "=") range.first + 2 else range.first

        val names = (from until range.second).filter {
            tokens[it].isName &&
                textOf(at = it + 1) != "(" &&
                textOf(at = it) != THIS
        }

        val isIt = names.firstOrNull()?.let { tokens[it].text } == "it"
        val lambda = if (isIt) lambdaReceiverOf(at = names.first()) else null

        val written = lambda?.let {
            namesIn(range = it) + names.drop(n = 1).map { tokens[it].text }
        }
            ?: names.map { tokens[it].text }

        return written + (from until range.second).flatMap { templateNamesOf(at = it) }
    }

    // The names of values in the templates of the literal at [at]: `line` of `"$line"`, `row` of `"${row.trim()}"`,
    // a lambda's `it` by what the lambda is called on.
    private fun templateNamesOf(at: Int): List<String> = tokens[at]
        .literal
        ?.parts
        .orEmpty()
        .filterIsInstance<LiteralPart.Code>()
        .flatMap { part ->
            val inside = values.kotlin.tokensOf(start = part.start, end = part.end)

            inside.filterIndexed { index, it ->
                it.isName &&
                    inside.getOrNull(index = index + 1)?.text != "(" &&
                    it.text != THIS
            }
        }
        .flatMap { name ->
            val lambda = if (name.text == "it") lambdaReceiverOf(at = at) else null
            lambda?.let { namesIn(range = it) } ?: listOf(name.text)
        }

    /** What the lambda the token at [at] is in is called on: `lines` of `lines.map { it.split('|') }`. */
    fun lambdaReceiverOf(at: Int): Pair<Int, Int>? {
        val open = generateSequence(seed = openers[at].takeIf { it >= 0 }) {
            openers[it].takeIf { open -> open >= 0 }
        }.firstOrNull {
            textOf(at = it) == "{"
        } ?: return null

        val isCalledOn = open >= 2 && textOf(at = open - 2) in MEMBER
        return if (isCalledOn) before(at = open - 2) else null
    }

    /**
     * Whether a call with no receiver at [at] reads a text: the innermost scope function's block it is in is on a
     * text by its names (`with(l) { … }`, `l.run { … }`, not `with(config)`), or, in none, it is in an extension of a
     * text (`fun String.isQuote() = startsWith("> ")`).
     */
    fun isTextScope(at: Int): Boolean {
        val scope = generateSequence(seed = openers[at].takeIf { it >= 0 }) {
            openers[it].takeIf { open -> open >= 0 }
        }.firstNotNullOfOrNull {
            if (textOf(at = it) == "{") subjectOf(open = it) else null
        }

        val isTextSubject = scope?.let { ReadShapes.isTextChain(receiver = namesIn(range = it)) }
        return isTextSubject ?: isInTextExtension(at = at)
    }

    /**
     * Whether what [range] is read from is the text of the scope it is in, no value named: a call with no receiver
     * (`trim()`), `this`, a lambda's `it` over one, a template of one (`"$this"`); never a literal or a constant.
     */
    fun isScopeRoot(range: Pair<Int, Int>): Boolean {
        val root = tokens[range.first]
        val lambda = if (root.text == "it") lambdaReceiverOf(at = range.first) else null

        return when {
            root.literal != null -> {
                root.literal.parts.any { isTemplateScopeRoot(at = range.first, part = it) }
            }

            lambda != null -> {
                isScopeRoot(range = lambda)
            }

            else -> {
                val isCall = root.isName && textOf(at = range.first + 1) == "("
                root.text == THIS || isCall
            }
        }
    }

    // A template of the literal at [at] whose code opens on the scope's text: `"$this"`, `"${this.trim()}"`, a
    // lambda's `"$it"` over a call with no receiver.
    private fun isTemplateScopeRoot(at: Int, part: LiteralPart): Boolean {
        val code = part as? LiteralPart.Code ?: return false
        val inside = values.kotlin.tokensOf(start = code.start, end = code.end)
        val first = inside.firstOrNull() ?: return false
        val lambda = if (first.text == "it") lambdaReceiverOf(at = at) else null

        return when {
            lambda != null -> {
                isScopeRoot(range = lambda)
            }

            else -> {
                val isCall = first.isName && inside.getOrNull(index = 1)?.text == "("
                first.text == THIS || isCall
            }
        }
    }

    // What the block opened at [open] reads with no receiver, if it is a scope function's: `x` of `with(x) {`,
    // `x.run {` and `x.apply {`.
    private fun subjectOf(open: Int): Pair<Int, Int>? {
        val isWith =
            textOf(at = open - 1) == ")" && textOf(at = values.pairOf(index = open - 1) - 1) == "with"

        val isRun = textOf(at = open - 1) in SCOPES && textOf(at = open - 2) in MEMBER

        return when {
            isWith -> values.pairOf(index = open - 1) + 1 to open - 1
            isRun -> before(at = open - 2)
            else -> null
        }
    }

    // Whether a declaration the token at [at] is in extends a text, up to its function: `fun String.x()`,
    // `fun CharSequence?.x()`, `val String.isQuote get() = …`, its getter on a line of its own too.
    private fun isInTextExtension(at: Int): Boolean {
        for (declared in at - 1 downTo 0) {
            val keyword = textOf(at = declared)
            val isDeclaration = keyword == "fun" || keyword == "val"

            val isAround = isDeclaration && at < declarationEnd(declared = declared)

            if (!isAround) continue

            val isTextReceiver = textOf(at = declared + 1) in TEXT_TYPES &&
                textOf(at = declared + 2) in MEMBER

            if (isTextReceiver) return true
            if (keyword == "fun") return false
        }

        return false
    }

    // Where the declaration at [declared] ends: past its getter on a line of its own too (`val String.x: Boolean⏎
    // get() = …`).
    private fun declarationEnd(declared: Int): Int {
        val end = SourceValues.statementEnd(tokens = tokens, from = declared)
        val isGetter = textOf(at = declared) == "val" && textOf(at = end) == "get"
        return if (isGetter) SourceValues.statementEnd(tokens = tokens, from = end) else end
    }

    private fun openersOf(): IntArray {
        val open = ArrayDeque<Int>()

        return IntArray(size = tokens.size) { at ->
            val text = textOf(at = at)
            if (text in CLOSERS) open.removeLastOrNull()
            val opener = open.lastOrNull() ?: -1
            if (text in OPENERS) open.addLast(at)
            opener
        }
    }

    companion object {
        val MEMBER = setOf(".", "?.")
        val OPENERS = setOf("(", "[", "{")
        val CLOSERS = setOf(")", "]", "}")
        val KEYWORDS =
            setOf("return", "if", "else", "when", "in", "is", "val", "var", "throw", "fun")
        private const val THIS = "this"
        private val SCOPES = setOf("run", "apply")
        private val TEXT_TYPES = setOf("String", "CharSequence", "StringBuilder")
    }
}
