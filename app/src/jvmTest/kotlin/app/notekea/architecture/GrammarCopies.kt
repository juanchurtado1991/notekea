package app.notekea.architecture

/** A place a file reads text by a Markdown token: its line, its declaration, what it reads by and the tokens. */
internal data class GrammarCopy(
    val line: Int,
    val declaration: String,
    val matched: String,
    val tokens: List<String>
) {
    override fun toString(): String = "$line ($declaration): \"$matched\" $tokens"
}

/**
 * Where a Kotlin file reads text by the Markdown grammar's tokens ([MarkdownGrammarTest]): every regex, whatever it is
 * used for, and every token (a literal's or core's constant's value, [SourceValues]) given to kotlin.text's read API
 * ([READ]), compared (`==`, `in`, `when`) or set as a line's characters (`all { it == '-' }`). Writing is free.
 */
internal class GrammarCopies(
    source: String,
    core: Map<String, SourceValue>
) {
    private val values = SourceValues(kotlin = KotlinSource(source = source), core = core)
    private val kotlin = values.kotlin
    private val tokens = kotlin.tokens
    private val openers = openersOf()
    private val found = mutableListOf<GrammarCopy>()

    /** Each copy, in the file's order. */
    fun copies(): List<GrammarCopy> {
        tokens.indices.forEach { at ->
            val text = textOf(at = at)

            when {
                text == "when" -> branches(at = at)
                text == "==" || text == "!=" -> compared(at = at)
                (text == "in" || text == "!in") && !isLoop(at = at) -> held(at = at)
                text == "all" && textOf(at = at + 1) == "{" -> rule(at = at)
                tokens[at].isName && textOf(at = at + 1) == "(" -> call(at = at)
            }
        }

        return found.distinct().sortedBy { it.line }
    }

    private fun call(at: Int) {
        val name = tokens[at].text
        val isMember = textOf(at = at - 1) in MEMBER
        val owner = textOf(at = at - 2)
        val close = values.pairOf(index = at + 1)
        if (close < 0) return

        val arguments = values.splitAt(
            tokens = tokens,
            from = at + 2,
            to = close,
            symbol = ","
        )

        val first = arguments.take(n = 1)

        when {
            name == "Regex" && !isMember -> regex(ranges = first)
            name == "compile" && owner == "Pattern" -> regex(ranges = first)
            name in CONVERTERS && isMember -> regex(ranges = listOfNotNull(before(at = at - 1)))
            name == "fromLiteral" && owner == "Regex" -> read(ranges = first)
            name == "matches" && isMember -> read(ranges = first, isPattern = true)
            name in READ_FIRST && isMember -> read(ranges = first)
            name in READ && isMember -> read(ranges = arguments)
        }

        val isCollectionRead = name in READ_IN_COLLECTION && isMember

        if (isCollectionRead) {
            before(at = at - 1)?.let { read(ranges = listOf(it), isCollectionOnly = true) }
        }
    }

    // A value read by: its tokens as written; `matches`'s, as the regex it is too.
    private fun read(
        ranges: List<Pair<Int, Int>>,
        isPattern: Boolean = false,
        isCollectionOnly: Boolean = false
    ) = ranges.forEach { range ->
        val value = valueOf(range = range) ?: return@forEach
        if (isCollectionOnly && !value.isCollection) return@forEach

        val held = value.texts.flatMap {
            if (isPattern) MarkdownTokens.of(text = it) else MarkdownTokens.inText(text = it)
        }

        add(at = range.first, texts = value.texts, held = held)
    }

    private fun regex(ranges: List<Pair<Int, Int>>) = ranges.forEach { range ->
        val value = valueOf(range = range) ?: return@forEach

        add(
            at = range.first,
            texts = value.texts,
            held = value.texts.flatMap { MarkdownTokens.inRegex(pattern = it) }
        )
    }

    // `a == b`: either side read by the other.
    private fun compared(at: Int) = read(ranges = listOfNotNull(before(at = at), after(at = at)))

    // `a in b`: what is looked for, and the collection or text it is looked for in.
    private fun held(at: Int) {
        val left = before(at = at)
        val right = after(at = at)
        read(ranges = listOfNotNull(left, right))

        if (left != null && right != null) {
            markerSet(at = at, subject = left, ranges = listOf(right))
        }
    }

    // `when (subject) { a, b -> … }`: each branch's conditions compared with the subject.
    private fun branches(at: Int) {
        if (textOf(at = at + 1) != "(") return
        val subject = at + 2 to values.pairOf(index = at + 1)
        val open = subject.second + 1
        if (textOf(at = open) != "{") return
        val end = values.pairOf(index = open)
        var start = open + 1

        while (start < end) {
            val arrow = (start until end).firstOrNull {
                textOf(at = it) == "->"
            } ?: return

            val conditions = values.splitAt(tokens = tokens, from = start, to = arrow, symbol = ",")
            val isElse = textOf(at = start) == "else" || textOf(at = start) in KINDS
            if (!isElse) read(ranges = conditions)
            if (!isElse) markerSet(at = start, subject = subject, ranges = conditions)

            start = branchEnd(
                from = arrow + 1,
                end = end
            )
        }
    }

    // Two list markers or more (`'-', '*'`) looked for as a line's first character: a list's marker read.
    private fun markerSet(at: Int, subject: Pair<Int, Int>, ranges: List<Pair<Int, Int>>) {
        val chars = ranges.flatMap {
            valueOf(range = it)?.texts.orEmpty()
        }.filter { it.length == 1 }

        val markers = chars.filter {
            it in LIST_MARKERS
        }.distinct()

        val isList = markers.size >= 2 && isFirstChar(range = subject)
        if (isList) add(at = at, texts = markers, held = listOf("list"))
    }

    // `all { it == '-' }`: a line of a rule's or a setext underline's characters only.
    private fun rule(at: Int) {
        val open = at + 1
        val body = (open + 1 until values.pairOf(index = open)).toList()

        val test = if (textOf(at = body.getOrNull(index = 1) ?: -1) == "->") {
            body.drop(n = 2)
        } else {
            body
        }

        val isWholeTest = test.size == TEST_TOKENS && textOf(at = test[1]) == "=="
        if (!isWholeTest) return

        val char = test.firstNotNullOfOrNull {
            valueOf(range = it to it + 1)?.texts?.singleOrNull()
        }

        val isRule =
            char != null &&
                char.length == 1 &&
                char in RULE_CHARS

        if (isRule) add(at = at, texts = listOf("all { == '$char' }"), held = listOf("---"))
    }

    private fun branchEnd(from: Int, end: Int): Int {
        if (textOf(at = from) == "{") return values.pairOf(index = from) + 1
        var at = from

        while (at < end) {
            val isNextBranch = (at > from && tokens[at].isLineStart) || textOf(at = at) == ";"
            if (isNextBranch) return if (textOf(at = at) == ";") at + 1 else at
            at = if (textOf(at = at) in OPENERS) values.pairOf(index = at) + 1 else at + 1
        }

        return at
    }

    // The value of the tokens [range]: a lambda's `it` is the value of what the lambda is called on.
    private fun valueOf(range: Pair<Int, Int>): SourceValue? {
        val (from, to) = range
        if (from >= to) return null
        val isIt = to - from == 1 && tokens[from].text == "it"
        if (!isIt) return values.valueOf(from = from, to = to)

        val open = generateSequence(seed = openers[from]) {
            if (it < 0) null else openers[it]
        }
            .firstOrNull {
                it < 0 || textOf(at = it) == "{"
            }

        if (open == null ||
            open < 1 ||
            textOf(at = open - 2) !in MEMBER
        ) {
            return null
        }

        return before(at = open - 2)?.let { values.valueOf(from = it.first, to = it.second) }
    }

    // Whether [range] is a line's first character: `l.first()`, `l.firstOrNull()`, or a value set to one.
    private fun isFirstChar(range: Pair<Int, Int>): Boolean {
        val (from, to) = range

        val isCall =
            to - from >= 3 &&
                textOf(at = to - 3) in FIRST &&
                textOf(at = to - 2) == "("

        if (isCall) return true
        if (to - from != 1 || !tokens[from].isName) return false

        val declared = (0 until from).lastOrNull {
            textOf(at = it) == "val" &&
                textOf(at = it + 1) == tokens[from].text &&
                textOf(at = it + 2) == "="
        } ?: return false

        return isFirstChar(
            range = declared + 3 to SourceValues.statementEnd(
                tokens = tokens,
                from = declared + 3
            )
        )
    }

    // `for (x in xs)` is a loop, not a test.
    private fun isLoop(at: Int): Boolean = openers[at] > 0 && textOf(at = openers[at] - 1) == "for"

    // The operand that ends right before the token at [at]: `line.first()`, `MarkdownSyntax.QUOTE`, `"#"`.
    private fun before(at: Int): Pair<Int, Int>? {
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
    private fun after(at: Int): Pair<Int, Int>? {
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

    private fun textOf(at: Int): String = tokens.getOrNull(index = at)?.let {
        it.literal?.let { "" } ?: it.text
    } ?: ""

    // The innermost bracket each token is in, by its index; -1 at the file's top.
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

    private fun add(at: Int, texts: List<String>, held: List<String>) {
        if (held.isEmpty()) return

        found += GrammarCopy(
            line = kotlin.lineAt(offset = tokens[at].start),
            declaration = declarationOf(at = at),
            matched = texts
                .joinToString(separator = " | ")
                .replace(
                    oldValue = SourceValues.UNKNOWN.toString(),
                    newValue = "…"
                ),
            tokens = held.distinct()
        )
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

    companion object {
        /**
         * kotlin.text's API that reads a text by another (String, CharSequence and Char, from the stdlib's Strings,
         * StringsJVM and Regex sources), each argument judged; [READ_FIRST]'s judge their first only.
         */
        val READ = setOf(
            "startsWith", "endsWith", "removePrefix", "removeSuffix", "removeSurrounding", "indexOf", "lastIndexOf",
            "indexOfAny", "lastIndexOfAny", "contains", "split", "splitToSequence", "trim", "trimStart", "trimEnd",
            "matchEntire", "matchAt", "find", "findAll", "containsMatchIn", "regionMatches", "equals",
            "contentEquals", "compareTo", "commonPrefixWith", "commonSuffixWith", "containsAll"
        )

        /** Read by their first argument: what is looked for; the second is what is written or returned instead. */
        val READ_FIRST = setOf(
            "substringBefore", "substringAfter", "substringBeforeLast", "substringAfterLast", "replace", "replaceFirst",
            "replaceBefore", "replaceAfter", "replaceBeforeLast", "replaceAfterLast"
        )

        // The calls whose receiver, a collection, holds what is looked for: `listOf("---").contains(line)`.
        private val READ_IN_COLLECTION = setOf("contains", "indexOf", "lastIndexOf", "containsAll")
        private val CONVERTERS = setOf("toRegex", "toPattern")
        private val FIRST = setOf("first", "firstOrNull")
        private val MEMBER = setOf(".", "?.")
        private val OPENERS = setOf("(", "[", "{")
        private val CLOSERS = setOf(")", "]", "}")
        private val DECLARATIONS = setOf("fun", "val", "var")
        private val KINDS = setOf("is", "!is")
        private val KEYWORDS =
            setOf("return", "if", "else", "when", "in", "is", "val", "var", "throw", "fun")
        private const val LIST_MARKERS = "-*+"
        private const val RULE_CHARS = "-*_="
        private const val TEST_TOKENS = 3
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
    }
}
