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
 * Where a Kotlin file reads text by the Markdown grammar's tokens ([MarkdownGrammarTest]): every regex, and every token
 * (a literal's or a constant's value, [SourceValues]) given to kotlin.text's read API ([TextReads.READ]), compared
 * (`==`, `in`, `when`) or set as a line's characters (`all { it == '-' }`). Writing is free.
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
        val receiver = if (isMember) before(at = at - 1) else null
        val isRegexAnchored = isAnchoredAt(name = at, close = close)
        val isAnchored = name in TextReads.ANCHORING

        // A web address's `#` is its fragment's: `url.substringBefore('#')`.
        val isAddress = receiver?.let { isAddressNamed(range = it) } == true

        val isConverter = name in TextReads.CONVERTERS && isMember
        val isRegex = (name == "Regex" && !isMember) || (name == "compile" && owner == "Pattern")
        val judged = if (name in TextReads.READ_FIRST) first else arguments

        when {
            isRegex -> {
                regex(ranges = first, isAnchored = isRegexAnchored)
            }

            isConverter -> {
                regex(ranges = listOfNotNull(receiver), isAnchored = isRegexAnchored)
            }

            name == "fromLiteral" && owner == "Regex" -> {
                read(ranges = first)
            }

            name == "matches" && isMember -> {
                read(ranges = first, isPattern = true, isAnchored = true)
            }

            name in TextReads.ALL && isMember -> {
                read(ranges = judged, isAnchored = isAnchored, isAddress = isAddress)
            }
        }

        val isCollectionRead = name in TextReads.IN_COLLECTION && isMember

        if (isCollectionRead && receiver != null) {
            read(
                ranges = listOf(receiver),
                isCollectionOnly = true,
                isAnchored = true,
                isWhole = true
            )

            markerSet(
                at = at,
                subject = first.firstOrNull(),
                ranges = listOf(receiver)
            )
        }

        if (name in TextReads.TRIMS && isMember) trimmedMarkers(at = at, ranges = arguments)
    }

    // A set of chars trimmed off a line's start that holds a list's marker with a blank or another marker:
    // `l.trimStart('-', ' ')`, `l.trimStart('-', '*', '+')`.
    private fun trimmedMarkers(at: Int, ranges: List<Pair<Int, Int>>) {
        val chars = ranges
            .flatMap { valueOf(range = it)?.texts.orEmpty() }
            .filter { it.length == 1 }

        val isList = TextReads.isMarkerSet(chars = chars, isBlankRead = true)
        if (isList) add(at = at, texts = chars, held = listOf("list"))
    }

    // Whether the regex the call at [name] makes (`Regex(…)`, closed at [close]) is read whole or from a text's
    // start: given to `matches` (infix too), `matchEntire` or `startsWith`, or called on with one.
    private fun isAnchoredAt(name: Int, close: Int): Boolean {
        val opener = openers[name]
        val anchoring = TextReads.ANCHORING

        val isArgument =
            opener > 0 &&
                textOf(at = opener) == "(" &&
                textOf(at = opener - 1) in anchoring

        val isInfix = textOf(at = name - 1) in anchoring
        val isCalledOn = textOf(at = close + 1) in MEMBER && textOf(at = close + 2) in anchoring

        return isArgument ||
            isInfix ||
            isCalledOn
    }

    // Whether the value [range] ends in names a web address: `url`, `pageUrl`, `link.href`, `address`.
    private fun isAddressNamed(range: Pair<Int, Int>): Boolean {
        val last = (range.first until range.second).lastOrNull { tokens[it].isName } ?: return false
        return TextReads.isAddressName(name = tokens[last].text)
    }

    // A value read by: its tokens as written; `matches`'s, as the regex it is too.
    // A value read by: its tokens as written, from its start when the read [isAnchored] there; `matches`'s, as the
    // regex it is too. A web address's `#` ([isAddress]) is no tag's.
    private fun read(
        ranges: List<Pair<Int, Int>>,
        isPattern: Boolean = false,
        isCollectionOnly: Boolean = false,
        isAnchored: Boolean = false,
        isAddress: Boolean = false,
        isWhole: Boolean = false
    ) = ranges.forEach { range ->
        val value = valueOf(range = range) ?: return@forEach
        if (isCollectionOnly && !value.isCollection) return@forEach

        val held = value.texts.flatMap {
            if (isPattern) {
                MarkdownTokens.of(text = it, isAnchored = isAnchored)
            } else {
                MarkdownTokens.inText(
                    text = it,
                    isAnchored = isAnchored,
                    isPipeAlone = isAnchored && !isWhole
                )
            }
        }

        add(
            at = range.first,
            texts = value.texts,
            held = held.filterNot {
                isAddress && it == "#"
            }
        )
    }

    private fun regex(ranges: List<Pair<Int, Int>>, isAnchored: Boolean) = ranges.forEach { range ->
        val value = valueOf(range = range) ?: return@forEach

        add(
            at = range.first,
            texts = value.texts,
            held = value.texts.flatMap {
                MarkdownTokens.inRegex(pattern = it, isAnchored = isAnchored)
            }
        )
    }

    // `a == b`: either side read by the other, whole; a line's first character compared with a table's pipe.
    private fun compared(at: Int) {
        val left = before(at = at)
        val right = after(at = at)

        read(
            ranges = listOfNotNull(left, right),
            isAnchored = true,
            isWhole = true
        )

        if (left != null && right != null) {
            listOf(left to right, right to left).forEach { (subject, other) ->
                val isPipe = valueOf(range = other)?.texts == listOf(PIPE)
                val isRow = isPipe && isFirstChar(range = subject)
                if (isRow) add(at = at, texts = listOf(PIPE), held = listOf(PIPE))
            }
        }
    }

    // `a in b`: what is looked for, and the collection (whole, so anchored) or text it is looked for in.
    private fun held(at: Int) {
        val left = before(at = at)
        val right = after(at = at)
        val isCollection = right?.let { valueOf(range = it)?.isCollection } == true

        read(
            ranges = listOfNotNull(left, right),
            isAnchored = isCollection,
            isWhole = true
        )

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

            // `in "-*+" ->`: what the subject is looked for in.
            val isIn = textOf(at = start) == "in" || textOf(at = start) == "!in"
            val from = if (isIn) start + 1 else start
            val conditions = values.splitAt(tokens = tokens, from = from, to = arrow, symbol = ",")
            val isElse = textOf(at = start) == "else" || textOf(at = start) in KINDS

            if (!isElse) {
                read(
                    ranges = conditions,
                    isAnchored = !isIn,
                    isWhole = true
                )
            }

            if (!isElse) markerSet(at = start, subject = subject, ranges = conditions)

            start = branchEnd(
                from = arrow + 1,
                end = end
            )
        }
    }

    // Two list markers or more (`'-', '*'`, `"-*+"`, each character of a text one) looked for as a line's first
    // character: a list's marker read.
    private fun markerSet(at: Int, ranges: List<Pair<Int, Int>>, subject: Pair<Int, Int>?) {
        if (subject == null) return

        val chars = ranges.flatMap { valueOf(range = it)?.texts.orEmpty() }.flatMap { text ->
            text.map { it.toString() }
        }

        val isSet = TextReads.isMarkerSet(chars = chars, isBlankRead = false)
        val isList = isSet && isFirstChar(range = subject)

        if (isList) {
            add(
                at = at,
                texts = chars.filter {
                    it in TextReads.LIST_MARKERS
                }.distinct(),
                held = listOf("list")
            )
        }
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

    // Whether [range] is a line's first character: `l.first()`, `l[0]`, `l.getOrNull(0)`, `l.take(1)`,
    // `l.substring(0, 1)`, or a value set to one.
    private fun isFirstChar(range: Pair<Int, Int>): Boolean {
        val (from, to) = range
        val close = to - 1
        val open = values.pairOf(index = close)
        val isBracketed = textOf(at = close) in CLOSERS && open > from

        if (isBracketed) {
            val name = if (textOf(at = close) == "]") "[" else textOf(at = open - 1)
            val arguments = (open + 1 until close).joinToString(separator = "") { textOf(at = it) }
            return TextReads.FIRST_READS[name] == arguments
        }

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
        private const val PIPE = "|"
        private val MEMBER = setOf(".", "?.")
        private val OPENERS = setOf("(", "[", "{")
        private val CLOSERS = setOf(")", "]", "}")
        private val DECLARATIONS = setOf("fun", "val", "var")
        private val KINDS = setOf("is", "!is")
        private val KEYWORDS =
            setOf("return", "if", "else", "when", "in", "is", "val", "var", "throw", "fun")
        private const val RULE_CHARS = "-*_="
        private const val TEST_TOKENS = 3
    }
}
