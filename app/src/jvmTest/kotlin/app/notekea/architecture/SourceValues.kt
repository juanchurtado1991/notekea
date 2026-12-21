package app.notekea.architecture

/**
 * The values of a Kotlin file's literals and names, as far as they are written in it ([GrammarCopies]): literals,
 * their templates, `+`, `plus`, `Regex.escape`, `repeat`, collections, the file's own constants, and [core]'s (every
 * file's) by their qualified name, an import's simple name or alias (`as S`), a companion's or a package's.
 */
internal class SourceValues(
    val kotlin: KotlinSource,
    private val core: Map<String, SourceValue>
) {
    private val pairs = pairsOf(tokens = kotlin.tokens)
    private val declared = declarationsOf(tokens = kotlin.tokens)
    private val imported = importsOf(code = kotlin.code)
    private val packageName = PACKAGE
        .find(input = kotlin.code)
        ?.groupValues
        ?.get(1)
        .orEmpty()
    private val reading = mutableSetOf<String>()
    private val known = mutableMapOf<String, SourceValue?>()

    /** The tokens' matching brackets, by index: `(` to `)` and back, and so for `[` and `{`. */
    fun pairOf(index: Int): Int = pairs.getOrElse(index = index) {
        -1
    }

    /** The value of the tokens [from] until [to] of [tokens]; null when nothing in it is written in the source. */
    fun valueOf(from: Int, to: Int, tokens: List<SourceToken> = kotlin.tokens): SourceValue? {
        val terms = splitAt(tokens = tokens, from = from, to = to, symbol = "+")
        val values = terms.map { (start, end) -> termOf(tokens = tokens, from = start, to = end) }
        if (values.all { it == null }) return null
        if (values.size == 1) return values.single()
        if (values.any { it?.isCollection == true }) return null

        val text = values.joinToString(separator = "") {
            it?.texts?.single() ?: UNKNOWN.toString()
        }

        return SourceValue(texts = listOf(text))
    }

    /**
     * The values of the constants declared in this file, by the object or class that holds them
     * (`MarkdownSyntax.FENCE`) or, at the file's top, by its package: what [core] is made of, read from every file.
     */
    fun constants(): Map<String, SourceValue> = declared
        .keys
        .mapNotNull { name ->
            val key = keyOf(name = name) ?: return@mapNotNull null

            constantOf(name = name)?.let {
                key to it
            }
        }
        .toMap()

    // A constant's key in [core]: its object's or class's (`MarkdownSyntax.FENCE`), else its package's when it is
    // declared at the file's top (`app.notekea.c.TOP`); null in a function.
    private fun keyOf(name: String): String? {
        val at = declared.getValue(name).first
        val owner = ownerOf(at = at)

        return when {
            owner != null -> "$owner.$name"
            isTopLevel(at = at) -> "$packageName.$name"
            else -> null
        }
    }

    // Whether the token at [at] is in no bracket: at the file's top.
    private fun isTopLevel(at: Int): Boolean {
        val tokens = kotlin.tokens
        var index = at - 1

        while (index >= 0) {
            val text = tokens[index].literal?.let { "" } ?: tokens[index].text
            if (text in OPENERS) return false
            if (text in CLOSERS) index = pairOf(index = index)
            index--
        }

        return true
    }

    // The object or class whose body the token at [at] is in, a companion's class for its companion; null in a
    // function or at the file's top.
    private fun ownerOf(at: Int): String? {
        val tokens = kotlin.tokens
        var index = at - 1

        while (index >= 0) {
            val text = tokens[index].literal?.let { "" } ?: tokens[index].text

            if (text == "{") {
                val header = (index - 1 downTo 0).takeWhile {
                    tokens[it].text !in BOUNDARIES || tokens[it].literal != null
                }

                // The nearest word that declares the block (never `A::class`): a named type's is its owner, a
                // companion's is in its class's; a function's, an anonymous object's, an `init`'s or a lambda's none.
                val opener = header.firstOrNull {
                    tokens[it].text in DECLARING && tokens.getOrNull(index = it - 1)?.text != "::"
                } ?: return null

                val name = tokens.getOrNull(index = opener + 1)?.takeIf { it.isName }
                if (name != null && tokens[opener].text in OWNERS) return name.text
                if (tokens.getOrNull(index = opener - 1)?.text != "companion") return null
            }

            if (text in CLOSERS) index = pairOf(index = index)
            index--
        }

        return null
    }

    /** The ranges of the top-level pieces of [from] until [to] split at [symbol] (`+`, `,`). */
    fun splitAt(
        tokens: List<SourceToken>,
        from: Int,
        to: Int,
        symbol: String
    ): List<Pair<Int, Int>> {
        val pieces = mutableListOf<Pair<Int, Int>>()
        var start = from
        var depth = 0

        (from until to).forEach {
            val text = tokens[it].literal?.let { "" } ?: tokens[it].text
            if (text in OPENERS) depth++
            if (text in CLOSERS) depth--

            if (depth == 0 && text == symbol) {
                pieces += start to it
                start = it + 1
            }
        }

        return pieces + (start to to)
    }

    private fun termOf(tokens: List<SourceToken>, from: Int, to: Int): SourceValue? {
        val start = if (isNamedArgument(tokens = tokens, at = from, to = to)) from + 2 else from
        if (start >= to) return null
        val first = tokens[start]
        val last = tokens[to - 1]
        val literal = first.literal

        return when {
            start == to - 1 && literal != null -> {
                literalValueOf(literal = literal)
            }

            first.text == "(" &&
                last.text == ")" &&
                isPair(tokens, start, to - 1) -> {
                valueOf(
                    from = start + 1,
                    to = to - 1,
                    tokens = tokens
                )
            }

            isPath(tokens = tokens, from = start, to = to) -> {
                nameOf(path = pathOf(tokens = tokens, from = start, to = to))
            }

            last.text == ")" -> {
                callOf(tokens = tokens, from = start, to = to)
            }

            else -> {
                null
            }
        }
    }

    // `Regex.escape(x)`, `x.repeat(3)`, `x.toString()`, `listOf(a, b)`.
    private fun callOf(tokens: List<SourceToken>, from: Int, to: Int): SourceValue? {
        val open = openOf(
            tokens = tokens,
            close = to - 1
        ) ?: return null

        val name = tokens
            .getOrNull(index = open - 1)
            ?.takeIf { it.isName }
            ?.text ?: return null

        val isMember = open - 2 >= from && tokens[open - 2].text in MEMBER

        val inside = splitAt(
            tokens = tokens,
            from = open + 1,
            to = to - 1,
            symbol = ","
        )

        val receiver = if (isMember) {
            valueOf(
                from = from,
                to = open - 2,
                tokens = tokens
            )
        } else {
            null
        }

        return when {
            name in COLLECTIONS && open - 1 == from -> {
                collectionOf(tokens = tokens, elements = inside)
            }

            name == "escape" && isMember -> {
                valueOf(
                    from = open + 1,
                    to = to - 1,
                    tokens = tokens
                )?.mapped { "\\Q$it\\E" }
            }

            name == "repeat" && isMember -> {
                receiver?.mapped { it.repeat(n = countOf(tokens, inside.single())) }
            }

            name == "plus" && isMember -> {
                val added = valueOf(
                    from = open + 1,
                    to = to - 1,
                    tokens = tokens
                )?.texts?.singleOrNull()

                added?.let { text ->
                    receiver?.mapped {
                        it + text
                    }
                }
            }

            name == "toString" && isMember -> {
                receiver
            }

            else -> {
                null
            }
        }
    }

    private fun collectionOf(
        tokens: List<SourceToken>,
        elements: List<Pair<Int, Int>>
    ): SourceValue? {
        val texts = elements
            .filter { (start, end) -> start < end }
            .mapNotNull { (start, end) -> valueOf(from = start, to = end, tokens = tokens) }
            .flatMap { it.texts }

        return if (texts.isEmpty()) null else SourceValue(texts = texts, isCollection = true)
    }

    private fun countOf(tokens: List<SourceToken>, range: Pair<Int, Int>): Int {
        val start = if (isNamedArgument(tokens, range.first, range.second)) {
            range.first + 2
        } else {
            range.first
        }

        return tokens.getOrNull(index = start)?.text?.toIntOrNull() ?: 1
    }

    private fun literalValueOf(literal: SourceLiteral): SourceValue {
        val text = literal.parts.joinToString(separator = "") { part ->
            when (part) {
                is LiteralPart.Text -> {
                    part.text
                }

                is LiteralPart.Code -> {
                    val inside = kotlin.tokensOf(start = part.start, end = part.end)

                    valueOf(
                        tokens = inside,
                        from = 0,
                        to = inside.size
                    )?.texts?.singleOrNull() ?: UNKNOWN.toString()
                }
            }
        }

        return SourceValue(texts = listOf(text))
    }

    // A name as the file sees it: the file's own, else [core]'s by its path, an import's head written out.
    private fun nameOf(path: List<String>): SourceValue? {
        val simple = path.singleOrNull()
        if (simple != null && simple in declared) return constantOf(name = simple)
        val head = imported[path.first()]

        val full = (head ?: path.take(n = 1)).plus(elements = path.drop(n = 1)).filter {
            it != COMPANION
        }

        val samePackage = "$packageName.$simple".takeIf {
            simple != null && head == null
        }

        return listOfNotNull(
            full.takeLast(n = 2).joinToString(separator = "."),
            full.joinToString(separator = "."),
            samePackage
        ).firstNotNullOfOrNull {
            core[it]
        }
    }

    private fun constantOf(name: String): SourceValue? {
        if (name in known) return known[name]
        if (!reading.add(name)) return null
        val (from, to) = declared.getValue(name)

        val tokens = kotlin.tokens

        val at = (from - 1 downTo 1).first {
            tokens[it].text == name && tokens[it - 1].text == "val"
        } - 1

        val isSeparator = ReadShapes.isTrustedSeparator(
            name = name,
            isConstant = tokens.getOrNull(index = at - 1)?.text == "const" || isTopLevel(at = at),
            initializer = tokens.subList(fromIndex = from, toIndex = to),
            packageName = packageName
        )

        val value = valueOf(from = from, to = to)?.copy(isSeparator = isSeparator)
        reading -= name
        known[name] = value
        return value
    }

    private fun openOf(tokens: List<SourceToken>, close: Int): Int? {
        var depth = 0

        for (at in close downTo 0) {
            val text = tokens[at].literal?.let { "" } ?: tokens[at].text
            if (text in CLOSERS) depth++
            if (text in OPENERS) depth--
            if (depth == 0) return at.takeIf { text == "(" }
        }

        return null
    }

    private fun isPair(tokens: List<SourceToken>, open: Int, close: Int): Boolean =
        openOf(tokens = tokens, close = close) == open

    private fun SourceValue.mapped(
        change: (String) -> String
    ): SourceValue = copy(texts = texts.map(change))

    companion object {
        /** A part of a text that the source does not hold, as a variable's value: never a token. */
        const val UNKNOWN = '\u0000'

        val COLLECTIONS = setOf(
            "listOf",
            "setOf",
            "arrayOf",
            "charArrayOf",
            "mutableListOf",
            "mutableSetOf",
            "hashSetOf",
            "listOfNotNull"
        )

        private val MEMBER = setOf(".", "?.")
        private val OWNERS = setOf("object", "class", "interface")
        private val DECLARING = OWNERS + "fun"
        private val BOUNDARIES = setOf("{", "}", ";")
        private val OPENERS = setOf("(", "[", "{")
        private val CLOSERS = setOf(")", "]", "}")
        private const val COMPANION = "Companion"
        private val IMPORT = Regex(
            pattern = "^import\\s+([\\w.]+)(?:\\s+as\\s+(\\w+))?\\s*$",
            option = RegexOption.MULTILINE
        )
        private val PACKAGE = Regex(
            pattern = "^package\\s+([\\w.]+)",
            option = RegexOption.MULTILINE
        )

        private fun isNamedArgument(tokens: List<SourceToken>, at: Int, to: Int): Boolean =
            at + 1 < to &&
                tokens[at].isName &&
                tokens[at + 1].text == "="

        private fun isPath(tokens: List<SourceToken>, from: Int, to: Int): Boolean =
            (from until to).all {
                val isNameAt = (it - from) % 2 == 0
                if (isNameAt) tokens[it].isName else tokens[it].text == "."
            }

        private fun pathOf(tokens: List<SourceToken>, from: Int, to: Int): List<String> =
            (from until to step 2).map { tokens[it].text }

        // Each import's path by the name the file reads it by: `import a.b.MarkdownSyntax.FENCE` and
        // `import a.b.MarkdownSyntax as S` make `FENCE` and `S` paths' heads.
        private fun importsOf(code: String): Map<String, List<String>> = IMPORT
            .findAll(input = code)
            .associate {
                val (path, alias) = it.destructured
                val names = path.split('.')
                alias.ifEmpty { names.last() } to names
            }

        private fun pairsOf(tokens: List<SourceToken>): IntArray {
            val pairs = IntArray(size = tokens.size) {
                -1
            }

            val open = ArrayDeque<Int>()

            tokens.forEachIndexed { index, token ->
                if (token.literal == null && token.text in OPENERS) open.addLast(index)

                if (token.literal == null &&
                    token.text in CLOSERS &&
                    open.isNotEmpty()
                ) {
                    val start = open.removeLast()
                    pairs[start] = index
                    pairs[index] = start
                }
            }

            return pairs
        }

        // `val NAME = …` and `const val NAME = …`: the tokens of what it is set to, up to the statement's end.
        private fun declarationsOf(tokens: List<SourceToken>): Map<String, Pair<Int, Int>> {
            val found = mutableMapOf<String, Pair<Int, Int>>()

            tokens.forEachIndexed { index, token ->
                val name = tokens.getOrNull(index = index + 1)
                val type = index + 2 until minOf(index + TYPE_TOKENS, tokens.size)

                val equals = type.firstOrNull {
                    tokens[it].text == "="
                } ?: return@forEachIndexed

                val isTyped = (index + 2 until equals).all {
                    tokens[it].isName || tokens[it].text in TYPE
                }

                val isDeclared =
                    token.text == "val" &&
                        name?.isName == true &&
                        isTyped

                if (isDeclared) {
                    found[name.text] = equals + 1 to statementEnd(
                        tokens = tokens,
                        from = equals + 1
                    )
                }
            }

            return found
        }

        private const val TYPE_TOKENS = 6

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
}
