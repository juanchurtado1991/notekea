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
    private val operands = TokenOperands(values = values)
    private val openers = operands.openers
    private val found = mutableListOf<GrammarCopy>()
    private val tests = StartTests(operands = operands)

    /** Each copy, in the file's order. */
    fun copies(): List<GrammarCopy> {
        tokens.indices.forEach { at ->
            val text = textOf(at = at)

            when {
                text == "when" -> branches(at = at)
                text == "==" || text == "!=" -> compared(at = at)
                (text == "in" || text == "!in") && !operands.isLoop(at = at) -> held(at = at)
                text == "all" && textOf(at = at + 1) == "{" -> rule(at = at)
                tokens[at].isName && textOf(at = at + 1) == "(" -> call(at = at)
                text in TextReads.ALL_TRIMS && textOf(at = at + 1) == "{" -> trimmedBy(at = at)
            }
        }

        tests.markerSets().forEach { (at, chars) ->
            add(at = at, texts = chars, held = listOf("list"))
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
        val receiver = if (isMember) operands.before(at = at - 1) else null
        val isRegexAnchored = isAnchoredAt(name = at, close = close)

        // A call with no receiver in a text's extension or scope reads it: `fun String.x() = startsWith("> ")`.
        val isTextRead = isMember || (name in TextReads.ALL && operands.isTextScope(at = at))

        val isConverter = name in TextReads.CONVERTERS && isMember
        val isKotlinText = owner == "text" && textOf(at = at - 4) == "kotlin"

        val isRegex =
            (name == "Regex" && (!isMember || isKotlinText)) || (name == "compile" && owner == "Pattern")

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

            name == "matches" && isTextRead -> {
                read(ranges = first, isPattern = true, isAnchored = true)
            }

            name in TextReads.ALL && isTextRead -> {
                textRead(name = name, arguments = arguments, receiver = receiver)
            }
        }

        if (receiver != null) {
            calledOn(at = at, close = close, arguments = arguments, receiver = receiver)
        }

        cut(at = at, arguments = arguments, isTextRead = isTextRead)
    }

    // A read of a text by [arguments]: its tokens; a web address's `#` is its fragment's (`url.substringBefore('#')`).
    private fun textRead(name: String, arguments: List<Pair<Int, Int>>, receiver: Pair<Int, Int>?) {
        val isAddress = receiver?.let { isAddressNamed(range = it) } == true

        val judged = if (name in TextReads.READ_FIRST) arguments.take(n = 1) else arguments

        read(
            ranges = judged,
            isAnchored = name in TextReads.ANCHORING,
            isAddress = isAddress
        )
    }

    // A call on [receiver]: a collection that holds what is looked for (`listOf("---").contains(line)`), and a
    // `startsWith` an `||` chain may join to others ([chains]).
    private fun calledOn(
        at: Int,
        close: Int,
        arguments: List<Pair<Int, Int>>,
        receiver: Pair<Int, Int>
    ) {
        val name = tokens[at].text
        val first = arguments.firstOrNull()

        if (name in TextReads.IN_COLLECTION) {
            read(
                ranges = listOf(receiver),
                isCollectionOnly = true,
                isAnchored = true,
                isWhole = true
            )

            markerSet(at = at, subject = first, ranges = listOf(receiver))
        }

        if (name == "startsWith" && first != null) {
            tested(
                start = receiver.first,
                end = close + 1,
                subject = receiver,
                value = first
            )
        }
    }

    // A text cut, searched or trimmed by a mark ([ReadShapes]), whatever it is on, or trimmed of a list's markers at
    // its start ([trimmedMarkers]).
    private fun cut(at: Int, arguments: List<Pair<Int, Int>>, isTextRead: Boolean) {
        val name = tokens[at].text

        val marks = arguments.flatMap { ReadShapes.marksOf(values = values, range = it) }

        val held = ReadShapes.heldOf(call = name, marks = marks)

        if (held != null) {
            add(
                at = at,
                texts = marks.distinct(),
                held = listOf(held)
            )
        }

        if (isTextRead && name in TextReads.TRIMS) trimmedMarkers(at = at, ranges = arguments)
    }

    // A trim by a predicate, its trailing lambda the argument: `l.trimStart { it == '*' }`.
    private fun trimmedBy(at: Int) {
        val lambda = at + 2 to values.pairOf(index = at + 1)
        cut(at = at, arguments = listOf(lambda), isTextRead = false)
    }

    // A test of a line's start in an `||` chain: `l.first() == '*'`, `l.startsWith('-')`, from [start] to [end].
    private fun tested(start: Int, end: Int, subject: Pair<Int, Int>, value: Pair<Int, Int>) {
        val texts = valueOf(range = value)?.texts ?: return

        val words = (subject.first until subject.second).joinToString(separator = "") {
            textOf(at = it)
        }

        tests.add(
            start = start,
            end = end,
            subject = words,
            chars = texts.map { it.take(n = 1) }
        )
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
        val left = operands.before(at = at)
        val right = operands.after(at = at)

        read(
            ranges = listOfNotNull(left, right),
            isAnchored = true,
            isWhole = true
        )

        if (left != null && right != null) {
            listOf(left to right, right to left).forEach { (subject, other) ->
                val isFirst = isFirstChar(range = subject)
                val isPipe = valueOf(range = other)?.texts == listOf(PIPE)
                if (isPipe && isFirst) add(at = at, texts = listOf(PIPE), held = listOf(PIPE))

                if (isFirst) {
                    tested(start = left.first, end = right.second, subject = subject, value = other)
                }
            }
        }
    }

    // `a in b`: what is looked for, and the collection (whole, so anchored) or text it is looked for in.
    private fun held(at: Int) {
        // An `in` that opens a line starts a `when` branch: it has no left operand (`in "abc" -> …`).
        val left = operands.before(at = at).takeUnless { tokens[at].isLineStart }
        val right = operands.after(at = at)
        val isCollection = right?.let { valueOf(range = it)?.isCollection } == true

        // `"|" in line` is `line.contains("|")` ([ReadShapes]).
        val mark = left?.takeUnless { isCollection }?.let {
            ReadShapes.heldOf(
                call = CONTAINS,
                marks = ReadShapes.marksOf(values = values, range = it)
            )
        }

        if (mark != null) add(at = at, texts = listOf(mark), held = listOf(mark))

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

            start = operands.branchEnd(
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

    // The value of the tokens [range]: a lambda's `it` is the value of what the lambda is called on.
    private fun valueOf(range: Pair<Int, Int>): SourceValue? {
        val (from, to) = range
        if (from >= to) return null
        val isIt = to - from == 1 && tokens[from].text == "it"
        if (!isIt) return values.valueOf(from = from, to = to)

        return operands.lambdaReceiverOf(at = from)?.let {
            values.valueOf(from = it.first, to = it.second)
        }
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
        if (tokens[from].text == "it") return isFirstCharIt(at = from)

        // A value set before [from], not the one it is in (`val line = line.trim()`).
        val declared = (0 until from).lastOrNull {
            textOf(at = it) == "val" &&
                textOf(at = it + 1) == tokens[from].text &&
                textOf(at = it + 2) == "=" &&
                SourceStatements.statementEnd(tokens = tokens, from = it + 3) <= from
        } ?: return false

        return isFirstChar(
            range = declared + 3 to SourceStatements.statementEnd(
                tokens = tokens,
                from = declared + 3
            )
        )
    }

    // A lambda's `it` called on a line's first character: `l.first().let { it == '*' }`.
    private fun isFirstCharIt(at: Int): Boolean =
        operands.lambdaReceiverOf(at = at)?.let { isFirstChar(range = it) } == true

    private fun textOf(at: Int): String = operands.textOf(at = at)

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
                at < SourceStatements.statementEnd(tokens = tokens, from = it)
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
        private const val CONTAINS = "contains"
        private val MEMBER = TokenOperands.MEMBER
        private val CLOSERS = TokenOperands.CLOSERS
        private val DECLARATIONS = setOf("fun", "val", "var")
        private val KINDS = setOf("is", "!is")
        private const val RULE_CHARS = "-*_="
        private const val TEST_TOKENS = 3
    }
}
