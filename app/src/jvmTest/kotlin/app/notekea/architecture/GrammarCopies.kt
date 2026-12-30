package app.notekea.architecture

internal data class GrammarCopy(
    val line: Int,
    val declaration: String,
    val matched: String,
    val tokens: List<String>
) {
    override fun toString(): String = "$line ($declaration): \"$matched\" $tokens"
}

internal class GrammarCopies(source: String, core: Map<String, SourceValue>) {
    private val values = SourceValues(KotlinSource(source), core)
    private val kotlin = values.kotlin
    private val tokens = kotlin.tokens
    private val operands = TokenOperands(values)
    private val openers = operands.openers
    private val found = mutableListOf<GrammarCopy>()
    private val tests = StartTests(operands)

    fun copies(): List<GrammarCopy> {
        tokens.indices.forEach { at ->
            val text = textOf(at)

            when {
                text == "when" -> branches(at)
                text == "==" || text == "!=" -> compared(at)
                (text == "in" || text == "!in") && !operands.isLoop(at) -> held(at)
                text == "all" && textOf(at = at + 1) == "{" -> rule(at)
                tokens[at].isName && textOf(at = at + 1) == "(" -> call(at)
                textOf(at = at + 1) == "{" -> calledWithLambda(at)
            }
        }

        tests.markerSets().forEach { (at, chars) ->
            add(at, chars, listOf("list"))
        }

        return found.distinct().sortedBy { it.line }
    }

    private fun call(at: Int) {
        val name = tokens[at].text
        val isMember = textOf(at = at - 1) in MEMBER
        val owner = textOf(at - 2)
        val close = values.pairOf(at + 1)
        if (close < 0) return

        val arguments = values.splitAt(
            tokens,
            at + 2,
            close,
            ","
        )

        val first = arguments.take(1)
        val receiver = if (isMember) operands.before(at - 1) else null
        val isRegexAnchored = isAnchoredAt(at, close)

        val isTextRead = isMember || (name in TextReads.ALL && operands.isTextScope(at))

        val isConverter = name in TextReads.CONVERTERS && isMember
        val isKotlinText = owner == "text" && textOf(at = at - 4) == "kotlin"

        val isRegex = (name == "Regex" && (!isMember || isKotlinText)) || (name == "compile" && owner == "Pattern")

        when {
            isRegex -> {
                regex(first, isRegexAnchored)
            }

            isConverter -> {
                regex(listOfNotNull(receiver), isRegexAnchored)
            }

            name == "fromLiteral" && owner == "Regex" -> {
                read(first)
            }

            name == "matches" && isTextRead -> {
                read(first, true, isAnchored = true)
            }

            name in TextReads.ALL && isTextRead -> {
                textRead(name, arguments, receiver)
            }
        }

        if (receiver != null) {
            calledOn(at, close, arguments, receiver)
        }

        cut(at, arguments)
        if (isTextRead && name in TextReads.TRIMS) trimmedMarkers(at, arguments)
    }

    // A web address's `#` is its fragment's (`url.substringBefore('#')`), not a Markdown token.
    private fun textRead(name: String, arguments: List<Pair<Int, Int>>, receiver: Pair<Int, Int>?) {
        val isAddress = receiver?.let { isAddressNamed(it) } == true

        val judged = if (name in TextReads.READ_FIRST) arguments.take(1) else arguments

        read(
            judged,
            isAnchored = name in TextReads.ANCHORING,
            isAddress = isAddress
        )
    }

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
                listOf(receiver),
                isCollectionOnly = true,
                isAnchored = true,
                isWhole = true
            )

            markerSet(at, subject = first, ranges = listOf(receiver))
        }

        if (name == "startsWith" && first != null) {
            tested(
                receiver.first,
                close + 1,
                receiver,
                first
            )
        }
    }

    private fun cut(at: Int, arguments: List<Pair<Int, Int>>) {
        val name = tokens[at].text

        val marks = arguments.flatMap { ReadShapes.marksOf(values, it) }

        val held = ReadShapes.heldOf(name, marks)

        if (held != null) {
            add(at, marks, listOf(held))
        }
    }

    // A trailing lambda may be a trim predicate; class bodies and `else` blocks read nothing.
    private fun calledWithLambda(at: Int) {
        cut(at, listOf(at + 2 to values.pairOf(at + 1)))
    }

    private fun tested(start: Int, end: Int, subject: Pair<Int, Int>, value: Pair<Int, Int>) {
        val texts = valueOf(value)?.texts ?: return

        val words = (subject.first until subject.second).joinToString("") {
            textOf(it)
        }

        tests.add(
            start,
            end,
            words,
            texts.map { it.take(1) }
        )
    }

    private fun trimmedMarkers(at: Int, ranges: List<Pair<Int, Int>>) {
        val chars = ranges
            .flatMap { valueOf(it)?.texts.orEmpty() }
            .filter { it.length == 1 }

        val isList = TextReads.isMarkerSet(chars, true)
        if (isList) add(at, chars, listOf("list"))
    }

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

    private fun isAddressNamed(range: Pair<Int, Int>): Boolean {
        val last = (range.first until range.second).lastOrNull { tokens[it].isName } ?: return false
        return TextReads.isAddressName(tokens[last].text)
    }

    private fun read(
        ranges: List<Pair<Int, Int>>,
        isPattern: Boolean = false,
        isCollectionOnly: Boolean = false,
        isAnchored: Boolean = false,
        isAddress: Boolean = false,
        isWhole: Boolean = false
    ) = ranges.forEach { range ->
        val value = valueOf(range) ?: return@forEach
        if (isCollectionOnly && !value.isCollection) return@forEach

        val held = value.texts.flatMap {
            if (isPattern) {
                MarkdownTokens.of(it, isAnchored)
            } else {
                MarkdownTokens.inText(
                    it,
                    isAnchored,
                    isAnchored && !isWhole
                )
            }
        }

        add(
            range.first,
            value.texts,
            held.filterNot {
                isAddress && it == "#"
            }
        )
    }

    private fun regex(ranges: List<Pair<Int, Int>>, isAnchored: Boolean) = ranges.forEach { range ->
        val value = valueOf(range) ?: return@forEach

        add(
            range.first,
            value.texts,
            value.texts.flatMap {
                MarkdownTokens.inRegex(it, isAnchored)
            }
        )
    }

    private fun compared(at: Int) {
        val left = operands.before(at)
        val right = operands.after(at)

        read(
            listOfNotNull(left, right),
            isAnchored = true,
            isWhole = true
        )

        if (left != null && right != null) {
            listOf(left to right, right to left).forEach { (subject, other) ->
                val isFirst = isFirstChar(subject)
                val isPipe = valueOf(range = other)?.texts == listOf(PIPE)
                if (isPipe && isFirst) add(at, listOf(PIPE), listOf(PIPE))

                if (isFirst) {
                    tested(left.first, right.second, subject, other)
                }
            }
        }
    }

    private fun held(at: Int) {
        val left = operands.before(at)
        val right = operands.after(at)
        val isCollection = right?.let { valueOf(it)?.isCollection } == true

        val mark = left?.takeUnless { isCollection }?.let {
            ReadShapes.heldOf(CONTAINS, ReadShapes.marksOf(values, it))
        }

        if (mark != null) add(at, listOf(mark), listOf(mark))

        read(
            listOfNotNull(left, right),
            isAnchored = isCollection,
            isWhole = true
        )

        if (left != null && right != null) {
            markerSet(at, subject = left, ranges = listOf(right))
        }
    }

    private fun branches(at: Int) {
        if (textOf(at = at + 1) != "(") return
        val subject = at + 2 to values.pairOf(at + 1)
        val open = subject.second + 1
        if (textOf(at = open) != "{") return
        val end = values.pairOf(open)
        var start = open + 1

        while (start < end) {
            val arrow = (start until end).firstOrNull {
                textOf(at = it) == "->"
            } ?: return

            val isIn = textOf(at = start) == "in" || textOf(at = start) == "!in"
            val from = if (isIn) start + 1 else start
            val conditions = values.splitAt(tokens, from, arrow, ",")
            val isElse = textOf(at = start) == "else" || textOf(at = start) in KINDS

            if (!isElse) {
                read(
                    conditions,
                    isAnchored = !isIn,
                    isWhole = true
                )
            }

            if (!isElse) markerSet(start, subject = subject, ranges = conditions)

            start = operands.branchEnd(arrow + 1, end)
        }
    }

    private fun markerSet(at: Int, ranges: List<Pair<Int, Int>>, subject: Pair<Int, Int>?) {
        if (subject == null) return

        val chars = ranges.flatMap { valueOf(it)?.texts.orEmpty() }.flatMap { text ->
            text.map { it.toString() }
        }

        val isSet = TextReads.isMarkerSet(chars, false)
        val isList = isSet && isFirstChar(subject)

        if (isList) {
            add(
                at,
                chars
                    .filter {
                        it in TextReads.LIST_MARKERS
                    }.distinct(),
                listOf("list")
            )
        }
    }

    private fun rule(at: Int) {
        val open = at + 1
        val body = (open + 1 until values.pairOf(open)).toList()

        val test = if (textOf(at = body.getOrNull(1) ?: -1) == "->") {
            body.drop(2)
        } else {
            body
        }

        val isWholeTest = test.size == TEST_TOKENS && textOf(at = test[1]) == "=="
        if (!isWholeTest) return

        val char = test.firstNotNullOfOrNull {
            valueOf(it to it + 1)?.texts?.singleOrNull()
        }

        val isRule =
            char != null &&
                char.length == 1 &&
                char in RULE_CHARS

        if (isRule) add(at, listOf("all { == '$char' }"), listOf("---"))
    }

    private fun valueOf(range: Pair<Int, Int>): SourceValue? {
        val (from, to) = range
        if (from >= to) return null
        val isIt = to - from == 1 && tokens[from].text == "it"
        if (!isIt) return values.valueOf(from, to)

        return operands.lambdaReceiverOf(from)?.let {
            values.valueOf(it.first, it.second)
        }
    }

    private fun isFirstChar(range: Pair<Int, Int>): Boolean {
        val (from, to) = range
        val close = to - 1
        val open = values.pairOf(close)
        val isBracketed = textOf(at = close) in CLOSERS && open > from

        if (isBracketed) {
            val name = if (textOf(at = close) == "]") "[" else textOf(open - 1)
            val arguments = (open + 1 until close).joinToString("") { textOf(it) }
            return TextReads.FIRST_READS[name] == arguments
        }

        if (to - from != 1 || !tokens[from].isName) return false
        if (tokens[from].text == "it") return isFirstCharIt(from)

        val declared = (0 until from).lastOrNull {
            textOf(at = it) == "val" &&
                textOf(at = it + 1) == tokens[from].text &&
                textOf(at = it + 2) == "=" &&
                SourceValues.statementEnd(tokens = tokens, from = it + 3) <= from
        } ?: return false

        return isFirstChar(declared + 3 to SourceValues.statementEnd(tokens, declared + 3))
    }

    private fun isFirstCharIt(at: Int): Boolean = operands.lambdaReceiverOf(at = at)?.let { isFirstChar(it) } == true

    private fun textOf(at: Int): String = operands.textOf(at)

    private fun add(at: Int, texts: List<String>, held: List<String>) {
        if (held.isEmpty()) return

        found += GrammarCopy(
            kotlin.lineAt(tokens[at].start),
            declarationOf(at),
            texts
                .joinToString(separator = " | ")
                .replace(SourceValues.UNKNOWN.toString(), "…"),
            held.distinct()
        )
    }

    private fun declarationOf(at: Int): String {
        val spans = (0 until at)
            .filter {
                textOf(at = it) in DECLARATIONS
            }.filter {
                at < SourceValues.statementEnd(tokens, it)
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
