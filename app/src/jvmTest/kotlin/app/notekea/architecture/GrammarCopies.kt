package app.notekea.architecture

/** A place a file matches text by a Markdown token: its line, its declaration, what it matches and the tokens. */
internal data class GrammarCopy(
    val line: Int,
    val declaration: String,
    val matched: String,
    val tokens: List<String>
) {
    override fun toString(): String = "$line ($declaration): \"$matched\" $tokens"
}

// Every expression a text is matched against is read for its value first ([SourceValues]): literals, templates, `+`,
// `Regex.escape`, `repeat`, collections, the file's constants and aliases and core's constants. A regex is read as
// the text it matches ([RegexText]); then the value is judged ([MarkdownTokens]).

/**
 * Where a Kotlin file matches text by the Markdown grammar's tokens ([MarkdownGrammarTest]): a token that opens a
 * line counts where the match is anchored there (`startsWith`, `^`, a whole line); a link's, fence's or box's anywhere.
 */
internal class GrammarCopies(
    source: String,
    core: Map<String, SourceValue>
) {
    private val values = SourceValues(kotlin = KotlinSource(source = source), core = core)
    private val kotlin = values.kotlin
    private val tokens = kotlin.tokens
    private val found = mutableListOf<GrammarCopy>()

    /** Each copy, in the file's order. */
    fun copies(): List<GrammarCopy> {
        tokens.indices.forEach { at ->
            val text = textOf(at = at)

            when {
                text == "when" -> branches(at = at)
                tokens[at].isName && tokens.getOrNull(index = at + 1)?.text == "(" -> call(at = at)
                text == "==" || text == "!=" -> compared(at = at)
                text == "in" || text == "!in" -> held(at = at)
            }
        }

        return found.distinct().sortedBy { it.line }
    }

    private fun call(at: Int) {
        val name = tokens[at].text
        val isMember = at > 0 && tokens[at - 1].text in MEMBER
        val close = values.pairOf(index = at + 1)
        if (close < 0) return

        val arguments = values.splitAt(
            tokens = tokens,
            from = at + 2,
            to = close,
            symbol = ","
        )

        val (from, to) = arguments.first()

        when {
            name == "Regex" && !isMember -> {
                regex(from = from, to = to, isWhole = false)
            }

            name == "toRegex" && isMember -> {
                before(at = at - 1)?.let { regex(it.first, it.second, isWhole = false) }
            }

            name == "matches" && isMember -> {
                regex(from = from, to = to, isWhole = true)
            }

            name in MATCHING && isMember -> {
                arguments.forEach { text(it.first, it.second, name in ANCHORED) }
            }

            name in SourceValues.COLLECTIONS -> {
                collection(at = at, close = close)
            }
        }
    }

    // `listOf("- ", "* ").any { line.startsWith(it) }`: the lambda after the collection says how it is matched.
    private fun collection(at: Int, close: Int) {
        val lambda = close + LAMBDA_AFTER
        val isMember = tokens.getOrNull(index = close + 1)?.text in MEMBER
        val isLambda = isMember && tokens.getOrNull(index = lambda)?.text == "{"
        if (!isLambda) return
        val end = values.pairOf(index = lambda)

        val calls = (lambda until end).map { tokens[it].text }.filter {
            it in MATCHING
        }

        if (calls.isEmpty()) return

        text(
            from = at,
            to = close + 1,
            isAnchored = calls.any {
                it in ANCHORED
            }
        )
    }

    // `line.first() == '#'`, `takeWhile { it == '>' }`, `all { it == '-' }`.
    private fun compared(at: Int) {
        val lambda = lambdaAround(at = at)
        val isRule = lambda == "all" && isOnlyTest(at = at)

        val isAnchored =
            lambda == null ||
                lambda in ANCHORED ||
                isRule

        listOfNotNull(before(at = at), after(at = at)).forEach { (from, to) ->
            val value = values.valueOf(from = from, to = to) ?: return@forEach
            val texts = if (isRule) value.texts.map { it.repeat(n = RULE_LENGTH) } else value.texts
            judge(at = from, texts = texts, isAnchored = isAnchored)
        }
    }

    // Whether the comparison at [at] is its lambda's whole test: `all { it == '-' }`, not `all { it.isLetter() ||
    // it == '-' }`.
    private fun isOnlyTest(at: Int): Boolean {
        val open = openerBefore(at = at) ?: return true

        return (open until values.pairOf(index = open)).none {
            textOf(at = it) == "||"
        }
    }

    // `"[[" in line` holds a text anywhere; `it in setOf('>', ' ')` and `char in "`~"` test a character.
    private fun held(at: Int) {
        val isLoop = textOf(at = at - 2) == "(" && textOf(at = at - LOOP_BEFORE) == "for"
        if (isLoop) return
        val left = before(at = at)?.let { values.valueOf(from = it.first, to = it.second) }

        if (left != null) {
            judge(at = at, texts = left.texts, isAnchored = false)
            return
        }

        val (from, to) = after(at = at) ?: return
        val right = values.valueOf(from = from, to = to) ?: return
        val lambda = lambdaAround(at = at)
        val isAnchored = lambda == null || lambda in ANCHORED

        val texts = if (right.isCollection) {
            right.texts
        } else {
            right.texts.single().map { it.toString() }
        }

        judge(at = at, texts = texts, isAnchored = isAnchored)
    }

    // `when (line.first()) { '#' -> … }`: a branch's value is compared with the subject whole.
    private fun branches(at: Int) {
        if (textOf(at = at + 1) != "(") return
        val open = values.pairOf(index = at + 1) + 1
        if (textOf(at = open) != "{") return
        val end = values.pairOf(index = open)
        var start = open + 1

        while (start < end) {
            val arrow = (start until end).firstOrNull {
                textOf(at = it) == "->"
            } ?: return

            values.splitAt(
                tokens = tokens,
                from = start,
                to = arrow,
                symbol = ","
            ).forEach { (from, to) ->
                values.valueOf(from = from, to = to)?.let {
                    judge(at = from, texts = it.texts, isAnchored = true)
                }
            }

            start = branchEnd(
                from = arrow + 1,
                end = end
            )
        }
    }

    private fun branchEnd(from: Int, end: Int): Int {
        if (textOf(at = from) == "{") return values.pairOf(index = from) + 1
        var at = from

        while (at < end) {
            val isNextBranch = at > from && tokens[at].isLineStart
            if (isNextBranch) break
            at = if (textOf(at = at) in OPENERS) values.pairOf(index = at) + 1 else at + 1
        }

        return at
    }

    private fun regex(from: Int, to: Int, isWhole: Boolean) {
        val value = values.valueOf(from = from, to = to) ?: return

        value.texts.forEach {
            val held = MarkdownTokens.inRegex(pattern = it, isWhole = isWhole)
            if (held.isNotEmpty()) add(at = from, matched = it, tokens = held)
        }
    }

    private fun text(from: Int, to: Int, isAnchored: Boolean) {
        val value = values.valueOf(from = from, to = to) ?: return
        judge(at = from, texts = value.texts, isAnchored = isAnchored)
    }

    private fun judge(at: Int, texts: List<String>, isAnchored: Boolean) {
        val held = MarkdownTokens.inChars(texts = texts, isAnchored = isAnchored)

        if (held.isNotEmpty()) {
            add(
                at = at,
                matched = texts.joinToString(separator = " | "),
                tokens = held
            )
        }
    }

    private fun add(at: Int, matched: String, tokens: List<String>) {
        val line = kotlin.lineAt(offset = this.tokens[at].start)

        val shown = matched.replace(
            oldValue = SourceValues.UNKNOWN.toString(),
            newValue = "…"
        )

        found += GrammarCopy(
            line = line,
            declaration = declarationOf(at = at),
            matched = shown,
            tokens = tokens
        )
    }

    // The operand that ends right before the token at [at]: `line.first()`, `MarkdownSyntax.QUOTE`, `"#"`.
    private fun before(at: Int): Pair<Int, Int>? {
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
    private fun after(at: Int): Pair<Int, Int>? {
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

    // The call whose lambda the token at [at] is in (`takeWhile` for `takeWhile { it == '#' }`), through blocks of
    // `if` and the like; null in a function's or a class's own body.
    private fun lambdaAround(at: Int): String? {
        var index = at - 1

        while (index >= 0) {
            val text = textOf(at = index)

            if (text == "{") {
                val header = (index - 1 downTo maxOf(0, index - HEADER_TOKENS)).takeWhile {
                    textOf(it) !in BOUNDARIES
                }

                if (header.any { textOf(at = it) in DECLARING }) return null

                lambdaName(open = index)?.takeIf {
                    it in LAMBDAS
                }?.let {
                    return it
                }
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

    // The function the token at [at] is in, else the value it sets: what a kept exception names.
    private fun declarationOf(at: Int): String {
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

    // A token's text as code: a literal is none, so a quoted "(" is never a bracket.
    private fun textOf(at: Int): String = tokens.getOrNull(index = at)?.let {
        it.literal?.let { "" } ?: it.text
    } ?: ""

    companion object {
        private const val CORE_PASSES = 3

        /** Core's constants by object and name, from its files' [sources]; a constant made of others' too. */
        fun coreOf(sources: List<String>): Map<String, SourceValue> =
            (1..CORE_PASSES).fold(initial = emptyMap()) { core, _ ->
                sources
                    .map {
                        SourceValues(kotlin = KotlinSource(source = it), core = core).constants()
                    }
                    .fold(initial = emptyMap()) { all, next ->
                        all + next
                    }
            }

        private const val RULE_LENGTH = 3
        private const val HEADER_TOKENS = 40
        private const val LAMBDA_AFTER = 3
        private const val LOOP_BEFORE = 4

        private val MEMBER = setOf(".", "?.")
        private val OPENERS = setOf("(", "[", "{")
        private val CLOSERS = setOf(")", "]", "}")
        private val BOUNDARIES = setOf("{", "}", ";")
        private val DECLARATIONS = setOf("fun", "val", "var")
        private val DECLARING = setOf("fun", "class", "object", "interface", "init", "get", "set")

        // The calls that take a lambda testing a text's characters or elements.
        private val LAMBDAS = setOf(
            "takeWhile", "dropWhile", "trimStart", "trimEnd", "takeLastWhile", "dropLastWhile", "all", "count", "any",
            "none", "filter", "filterNot", "indexOfFirst", "indexOfLast", "find", "first", "firstOrNull", "last",
            "lastOrNull", "partition"
        )

        private val KEYWORDS =
            setOf("return", "if", "else", "when", "in", "is", "val", "var", "throw", "fun")

        // The calls that match a text at a line's start, or the whole text.
        private val ANCHORED = setOf(
            "startsWith", "removePrefix", "removeSurrounding", "trimStart", "takeWhile", "dropWhile", "matches",
            "matchesAt", "regionMatches"
        )

        private val MATCHING = ANCHORED + setOf(
            "endsWith", "removeSuffix", "substringBefore", "substringAfter", "substringBeforeLast",
            "substringAfterLast", "indexOf", "lastIndexOf", "indexOfAny", "lastIndexOfAny", "contains", "replace",
            "replaceFirst", "split", "trim", "trimEnd", "count", "takeLastWhile", "dropLastWhile", "indexOfFirst",
            "indexOfLast"
        )
    }
}
