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
    private val walk = SourceWalk(values = values)
    private val found = mutableListOf<GrammarCopy>()

    // Single list markers matched where a line opens, by line: two on a line of `||` are a list's.
    private val markers = mutableMapOf<Int, Pair<Int, MutableSet<String>>>()

    /** Each copy, in the file's order. */
    fun copies(): List<GrammarCopy> {
        tokens.indices.forEach { at ->
            val text = walk.textOf(at = at)

            when {
                text == "when" -> branches(at = at)
                tokens[at].isName && tokens.getOrNull(index = at + 1)?.text == "(" -> call(at = at)
                isNamedCollection(at = at) -> collection(at = at, close = at)
                text == "==" || text == "!=" -> compared(at = at)
                text == "in" || text == "!in" -> held(at = at)
            }
        }

        markers
            .values
            .filter { (at, held) ->
                held.size >= 2 && isAlternatives(at = at)
            }
            .forEach { (at, held) ->
                add(
                    at = at,
                    matched = held.joinToString(separator = " | "),
                    tokens = listOf("list")
                )
            }

        return found.distinct().sortedBy { it.line }
    }

    private fun call(at: Int) {
        val name = tokens[at].text
        val isMember = at > 0 && tokens[at - 1].text in MEMBER
        val owner = walk.textOf(at = at - 2)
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

            name == "compile" && owner == "Pattern" -> {
                regex(from = from, to = to, isWhole = false)
            }

            name == "fromLiteral" && owner == "Regex" -> {
                text(arguments = arguments, isAnchored = false)
            }

            name == "toRegex" && isMember -> {
                walk.before(at = at - 1)?.let { regex(it.first, it.second, false) }
            }

            name == "matches" && isMember -> {
                regex(from = from, to = to, isWhole = true)
            }

            name in MATCHING && isMember -> {
                matched(at = at, arguments = arguments)
            }

            name in SourceValues.COLLECTIONS -> {
                collection(at = at, close = close)
            }
        }
    }

    // `line.startsWith("- ")`; on a text's lines, `lines().indexOf("---")` compares whole lines.
    private fun matched(at: Int, arguments: List<Pair<Int, Int>>) {
        val name = tokens[at].text
        val receiver = walk.before(at = at - 1)

        val isOverLines =
            name in ELEMENT_CALLS &&
                receiver != null &&
                walk.holdsLines(range = receiver)

        val judged = if (name in VARARG) arguments else arguments.take(n = 1)

        text(
            arguments = judged,
            isAnchored = name in ANCHORED || isOverLines
        )
    }

    // `marks.any { line.startsWith(it) }`, `marks` a collection of the file's.
    private fun isNamedCollection(at: Int): Boolean {
        val isCall =
            tokens[at].isName &&
                walk.textOf(at = at + 1) in MEMBER &&
                walk.textOf(at = at + 3) == "{"

        val isOwn = walk.textOf(at = at - 1) !in MEMBER

        return isCall &&
            isOwn &&
            values.valueOf(from = at, to = at + 1)?.isCollection == true
    }

    // `listOf("- ", "* ").any { line.startsWith(it) }`: the lambda after the collection says how it is matched.
    private fun collection(at: Int, close: Int) {
        val lambda = close + LAMBDA_AFTER
        val isMember = walk.textOf(at = close + 1) in MEMBER
        val isLambda = isMember && walk.textOf(at = lambda) == "{"
        if (!isLambda) return
        val end = values.pairOf(index = lambda)

        val calls = (lambda until end).map { tokens[it].text }.filter {
            it in MATCHING
        }

        if (calls.isEmpty()) return

        text(
            arguments = listOf(at to close + 1),
            isAnchored = calls.any {
                it in ANCHORED
            }
        )
    }

    // `line.first() == '#'`, `takeWhile { it == '>' }`, `all { it == '-' }`, `lines().count { it == "---" }`.
    private fun compared(at: Int) {
        val sides = listOfNotNull(walk.before(at = at), walk.after(at = at))
        if (sides.size < 2) return

        sides.forEachIndexed { index, side ->
            val value = values.valueOf(from = side.first, to = side.second) ?: return@forEachIndexed

            val match = matchOf(
                at = at,
                value = side,
                other = sides[1 - index],
                texts = value.texts
            )

            val texts = if (match == Match.RULE) {
                value.texts.map { it.repeat(n = RULE_LENGTH) }
            } else {
                value.texts
            }

            if (match != Match.NONE) {
                judge(
                    at = side.first,
                    texts = texts,
                    isAnchored = match != Match.ANYWHERE
                )
            }
        }
    }

    // A value compared with a line or its first character opens it; with a character of a text, it is anywhere in
    // it; a lone character's text compared with any other value (`t == ">"`, a token of a formula) is no Markdown.
    private fun matchOf(
        at: Int,
        value: Pair<Int, Int>,
        other: Pair<Int, Int>,
        texts: List<String>
    ): Match {
        val lambda = walk.lambdaAround(at = at)
        val isBare = other.second - other.first == 1 && tokens[other.first].isName

        val isCharLiteral =
            value.second - value.first == 1 && tokens[value.first].text.startsWith(prefix = "'")

        val isLoneChar = texts.all { it.length == 1 } && !isCharLiteral

        val isCharOfText =
            isBare &&
                lambda != null &&
                lambda !in ANCHORED &&
                !walk.isOverLines(at = at)

        return when {
            walk.isFirstChar(range = other) -> Match.ANCHORED
            lambda == "all" && walk.isOnlyTest(at = at) -> Match.RULE
            isCharOfText -> Match.ANYWHERE
            isBare && isLoneChar -> Match.NONE
            else -> Match.ANCHORED
        }
    }

    // `"[[" in line` holds a text anywhere; `it in setOf('>', ' ')` and `char in "`~"` test a character.
    private fun held(at: Int) {
        val isLoop = walk.textOf(at = at - 2) == "(" && walk.textOf(at = at - LOOP_BEFORE) == "for"
        if (isLoop) return
        val left = walk.before(at = at)?.let { values.valueOf(from = it.first, to = it.second) }

        if (left != null) {
            judge(at = at, texts = left.texts, isAnchored = false)
            return
        }

        val (from, to) = walk.after(at = at) ?: return
        val right = values.valueOf(from = from, to = to) ?: return
        val lambda = walk.lambdaAround(at = at)
        val isAnchored = lambda == null || lambda in ANCHORED

        val texts = if (right.isCollection) {
            right.texts
        } else {
            right.texts.single().map { it.toString() }
        }

        judge(at = at, texts = texts, isAnchored = isAnchored)
    }

    // `when (line.first()) { '-', '*' -> … }`: a branch's values are compared with the subject whole, together.
    private fun branches(at: Int) {
        if (walk.textOf(at = at + 1) != "(") return
        val subject = at + 2 to values.pairOf(index = at + 1)
        val open = subject.second + 1
        if (walk.textOf(at = open) != "{") return
        val end = values.pairOf(index = open)
        val isBare = subject.second - subject.first == 1 && tokens[subject.first].isName
        var start = open + 1

        while (start < end) {
            val arrow = (start until end).firstOrNull {
                walk.textOf(at = it) == "->"
            } ?: return

            val conditions = values.splitAt(tokens = tokens, from = start, to = arrow, symbol = ",")

            val texts = conditions.flatMap { (from, to) ->
                values.valueOf(from = from, to = to)?.texts.orEmpty()
            }

            val isChars = conditions.any { (from, to) ->
                to - from == 1 && tokens[from].text.startsWith(prefix = "'")
            }

            val isLoneChars = texts.all { it.length == 1 } && !isChars

            val isToken = isBare && isLoneChars
            val isJudged = texts.isNotEmpty() && !isToken
            if (isJudged) judge(at = start, texts = texts, isAnchored = true)

            start = branchEnd(
                from = arrow + 1,
                end = end
            )
        }
    }

    private fun branchEnd(from: Int, end: Int): Int {
        if (walk.textOf(at = from) == "{") return values.pairOf(index = from) + 1
        var at = from

        while (at < end) {
            val isNewLine = at > from && tokens[at].isLineStart
            val isNextBranch = isNewLine || walk.textOf(at = at) == ";"
            if (isNextBranch) return if (walk.textOf(at = at) == ";") at + 1 else at
            at = if (walk.textOf(at = at) in OPENERS) values.pairOf(index = at) + 1 else at + 1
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

    // The values of [arguments], matched together.
    private fun text(arguments: List<Pair<Int, Int>>, isAnchored: Boolean) {
        val texts = arguments.flatMap { (from, to) ->
            values.valueOf(from = from, to = to)?.texts.orEmpty()
        }

        if (texts.isNotEmpty()) {
            judge(
                at = arguments.first().first,
                texts = texts,
                isAnchored = isAnchored
            )
        }
    }

    private fun judge(at: Int, texts: List<String>, isAnchored: Boolean) {
        val held = MarkdownTokens.inChars(texts = texts, isAnchored = isAnchored)

        val isMarker =
            isAnchored &&
                held.isEmpty() &&
                texts.all { it in LIST_MARKERS }

        if (isMarker) markerAt(at = at, texts = texts)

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
            declaration = walk.declarationOf(at = at),
            matched = shown,
            tokens = tokens
        )
    }

    private fun markerAt(at: Int, texts: List<String>) {
        val line = kotlin.lineAt(offset = tokens[at].start)

        markers
            .getOrPut(key = line) {
                at to mutableSetOf()
            }
            .second += texts
    }

    // Whether the line of the token at [at] joins its tests by `||`, as alternatives.
    private fun isAlternatives(at: Int): Boolean {
        val line = kotlin.lineAt(offset = tokens[at].start)

        return tokens.indices.any {
            walk.textOf(at = it) == "||" && kotlin.lineAt(offset = tokens[it].start) == line
        }
    }

    private enum class Match { ANCHORED, ANYWHERE, RULE, NONE }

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
        private const val LAMBDA_AFTER = 3
        private const val LOOP_BEFORE = 4

        private val MEMBER = setOf(".", "?.")
        private val LIST_MARKERS = setOf("-", "*", "+")

        // The calls whose every argument is matched; the others match their first only (`replace`'s second is
        // what is written instead).
        private val VARARG =
            setOf("trimStart", "trimEnd", "trim", "split", "indexOfAny", "lastIndexOfAny")

        // The calls that, on a text's lines, compare whole lines: `lines().indexOf("---")`.
        private val ELEMENT_CALLS = setOf("indexOf", "lastIndexOf", "contains")
        private val OPENERS = setOf("(", "[", "{")
        private val CLOSERS = setOf(")", "]", "}")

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
