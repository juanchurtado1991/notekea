package app.notekea.architecture

// The tokens: a heading's or a tag's `#` and a quote's `>` that open what is matched, `[[`, `]]`, `](`, a callout's
// `[!`, a fence's run of three backticks or tildes, `---`, a list's marker at a line's start and a task's box.

/**
 * Where a Kotlin file reads the Markdown grammar by its tokens ([MarkdownGrammarTest]): a regex holding one, or a
 * literal, a constant of the file or one of core's holding one that a text is matched against.
 */
internal object GrammarCopies {
    /** Each copy in [source] as "line: what", given core's [constants] (name to value) that hold a token. */
    fun of(source: String, constants: Map<String, String>): List<String> {
        val kotlin = KotlinSource(source = source)
        val code = kotlin.code
        val copies = mutableListOf<String>()

        fun flag(start: Int, end: Int, text: String, name: String) {
            val tokens = when (contextOf(code = code, start = start, end = end)) {
                in REGEX_CALLS -> regexTokens(pattern = text)
                in MATCHING_CALLS -> textTokens(text = text)
                else -> emptyList()
            }

            if (tokens.isNotEmpty()) copies += "${kotlin.lineAt(offset = start)}: $name $tokens"
        }

        kotlin.literals.forEach {
            flag(start = it.start, end = it.end, text = it.text, name = "\"${it.text}\"")
        }

        constantsOf(kotlin = kotlin).forEach { (name, text) ->
            Regex(pattern = "(?<![\\w.])$name\\b").findAll(input = code).forEach {
                val end = it.range.last + 1
                val isDeclared = DECLARED.matchesAt(input = code, index = end)
                if (!isDeclared) flag(start = it.range.first, end = end, text = text, name = name)
            }
        }

        CORE_USE.findAll(input = code).forEach { use ->
            val value = constants[use.groupValues[1]] ?: return@forEach

            val context = contextOf(
                code = code,
                start = use.range.first,
                end = use.range.last + 1
            )

            val isMatched = context in MATCHING_CALLS && textTokens(text = value).isNotEmpty()
            if (isMatched) copies += "${kotlin.lineAt(offset = use.range.first)}: ${use.value}"
        }

        return copies
    }

    /** The string and char constants of core's grammar [source], by name: what [of] is given. */
    fun constantsIn(source: String): Map<String, String> {
        val kotlin = KotlinSource(source = source)

        return kotlin
            .literals
            .mapNotNull { literal ->
                val before = kotlin.code.take(n = literal.start)

                val name = CONSTANT
                    .find(input = before)
                    ?.groupValues
                    ?.get(1)

                name?.let {
                    it to literal.text
                }
            }
            .toMap()
    }

    // A file's own constants written as one literal: `private const val MARK = "# "`.
    private fun constantsOf(kotlin: KotlinSource): Map<String, String> {
        val named = kotlin.literals.mapNotNull { literal ->
            val before = kotlin.code.take(n = literal.start)

            val name = VALUE_OF
                .find(input = before)
                ?.groupValues
                ?.get(1)

            val isWhole = STATEMENT_END.matchesAt(input = kotlin.code, index = literal.end)

            name?.takeIf { isWhole }?.let {
                it to literal.text
            }
        }

        return named.toMap()
    }

    /** Tokens in [text] matched against a line: what it starts with, what it holds. */
    fun textTokens(text: String): List<String> {
        val trimmed = text.trim(' ', '\t', '\r', '\n')

        return listOfNotNull(
            "#".takeIf { trimmed.startsWith(prefix = "#") },
            ">".takeIf { trimmed.startsWith(prefix = ">") },
            "list".takeIf { LIST_MARKER.containsMatchIn(input = text.trimStart(' ', '\t')) },
            "fence".takeIf { FENCE.containsMatchIn(input = text) },
            "box".takeIf { BOX.containsMatchIn(input = text) }
        ) + HELD.filter {
            it in text
        }
    }

    /** Tokens in a regex's [pattern]: a `#`, a `>` where a quote's opens, links, fences, rules, markers and boxes. */
    fun regexTokens(pattern: String): List<String> {
        val read = pattern
            .replace(oldValue = "\\\\", newValue = "")
            .replace(regex = NAMED_GROUP, replacement = "(")
            .replace(oldValue = "(?<=", newValue = "(")
            .replace(oldValue = "(?<!", newValue = "(")

        val outside = CLASS.replace(input = read, replacement = "C")

        // A `#` in a class with `?`, `&` or `/` is an address's, not a heading's or a tag's.
        val isHash = UNESCAPED_HASH.containsMatchIn(input = outside) ||
            CLASS.findAll(input = read).any {
                '#' in it.value && !ADDRESS_CLASS.containsMatchIn(input = it.value)
            }

        return listOfNotNull(
            "#".takeIf { isHash },
            ">".takeIf { QUOTE.containsMatchIn(input = outside) },
            "[[".takeIf { WIKI_OPEN.containsMatchIn(input = outside) },
            "]]".takeIf { WIKI_CLOSE.containsMatchIn(input = outside) },
            "](".takeIf { LINK_MIDDLE.containsMatchIn(input = outside) },
            "fence".takeIf { REGEX_FENCE.containsMatchIn(input = read) },
            "---".takeIf { RULE.containsMatchIn(input = outside) },
            "[!".takeIf { CALLOUT.containsMatchIn(input = read) },
            "list".takeIf { REGEX_LIST.containsMatchIn(input = read) },
            "box".takeIf { REGEX_BOX.containsMatchIn(input = read) }
        )
    }

    // What a literal at [start] until [end] of [code] is given to: a comparison, `in`, a regex, or the call around it.
    private fun contextOf(code: String, start: Int, end: Int): String? {
        val before = code.take(n = start)
        val after = code.substring(startIndex = end)

        val isCompared = COMPARED_AFTER.containsMatchIn(input = before) ||
            COMPARED_BEFORE.matchesAt(input = after, index = 0)

        return when {
            isCompared -> COMPARED
            IN.matchesAt(input = after, index = 0) -> IN_OPERATOR
            TO_REGEX.matchesAt(input = after, index = 0) -> TO_REGEX_CALL
            else -> callAround(code = code, start = start)
        }
    }

    private fun callAround(code: String, start: Int): String? {
        var depth = 0
        var at = start - 1

        while (at >= 0) {
            val char = code[at]

            when {
                char in CLOSERS -> depth++
                char in OPENERS && depth > 0 -> depth--
                char == '[' -> return null
                char in OPENERS -> return calledBefore(code = code, at = at)
                char == ';' && depth == 0 -> return null
            }

            at--
        }

        return null
    }

    private fun calledBefore(code: String, at: Int): String? = CALLED
        .find(input = code.take(n = at))
        ?.groupValues
        ?.get(1)

    private const val COMPARED = "=="
    private const val IN_OPERATOR = "in"
    private const val TO_REGEX_CALL = "toRegex"
    private const val OPENERS = "([{"
    private const val CLOSERS = ")]}"

    private val REGEX_CALLS = setOf("Regex", TO_REGEX_CALL)

    private val MATCHING_CALLS = setOf(
        COMPARED, IN_OPERATOR, "startsWith", "endsWith", "removePrefix", "removeSuffix",
        "removeSurrounding", "substringBefore", "substringAfter", "substringBeforeLast",
        "substringAfterLast", "indexOf", "lastIndexOf", "contains", "replace", "replaceFirst",
        "split", "trim", "trimStart", "trimEnd", "count", "takeWhile", "dropWhile", "takeLastWhile",
        "dropLastWhile", "indexOfFirst", "indexOfLast"
    )

    private val HELD = listOf("[[", "]]", "](", "[!", "---")
    private val LIST_MARKER = Regex(pattern = "^(?:[-*+]|\\d{1,9}[.)])[ \\t]")
    private val FENCE = Regex(pattern = "`{3,}|~{3,}")
    private val BOX = Regex(pattern = "\\[[ xX]]")

    // Where a line's mark may open in a regex: its start, a group or an alternative, after optional spaces.
    private const val START = "(?:\\^|\\(\\?:|\\(|\\|)" +
        "(?:\\\\s[*+?]|\\\\s\\{[\\d,]+}| \\{[\\d,]+}|\\[ \\\\t][*+?]| ?[*?+]?)?"
    private val NAMED_GROUP = Regex(pattern = "\\(\\?<[A-Za-z]\\w*>")
    private val CLASS = Regex(pattern = "(?<!\\\\)\\[\\^?\\]?(?:\\\\.|[^\\]\\\\])*\\]")
    private val UNESCAPED_HASH = Regex(pattern = "(?<!\\\\)#")
    private val ADDRESS_CLASS = Regex(pattern = "[?&/]")
    private val QUOTE = Regex(pattern = "$START>|\\\\s\\?>")
    private val WIKI_OPEN = Regex(pattern = "\\\\\\[\\\\\\[")
    private val WIKI_CLOSE = Regex(pattern = "\\\\]\\\\]|]]")
    private val LINK_MIDDLE = Regex(pattern = "\\\\?]\\\\\\(")
    private val REGEX_FENCE = Regex(pattern = "`\\{3|~\\{3|```|~~~")
    private val RULE = Regex(pattern = "-{3}")
    private val CALLOUT = Regex(pattern = "\\\\\\[!")

    private val REGEX_LIST = Regex(
        pattern = START + "(?:\\[[-*+]{2,3}]|-(?:\\\\s| )|\\(\\?:-\\|\\\\\\*|\\\\d\\+\\\\\\.|\\\\d\\+\\[\\.\\)]|" +
            "\\\\d\\{\\d,?\\d*}\\[\\.\\)]|\\\\d\\{\\d,?\\d*}\\\\\\.)"
    )

    private val REGEX_BOX =
        Regex(pattern = "\\\\\\[(?:\\[[ xX]{2,3}]|[ xX.]|\\(\\.\\)|\\(\\[[ xX]{2,3}]\\))\\\\]")

    private val COMPARED_AFTER = Regex(pattern = "(?:==|!=)\\s*$")
    private val COMPARED_BEFORE = Regex(pattern = "\\s*(?:==|!=)")
    private val IN = Regex(pattern = "\\s*!?in\\b")
    private val TO_REGEX = Regex(pattern = "\\s*\\.toRegex\\(")
    private val CALLED = Regex(pattern = "([A-Za-z_]\\w*)\\s*(?:<[^()]*>)?\\s*$")
    private val CONSTANT = Regex(pattern = "const val (\\w+)\\s*=\\s*$")
    private val VALUE_OF = Regex(pattern = "\\bval\\s+(\\w+)\\s*(?::\\s*\\w+\\s*)?=\\s*$")
    private val STATEMENT_END = Regex(pattern = "[ \\t]*(?:\\n|$|\\))")
    private val DECLARED = Regex(pattern = "\\s*(?::\\s*\\w+\\s*)?=(?!=)")
    private val CORE_USE = Regex(pattern = "\\b(?:MarkdownSyntax|MarkdownPatterns)\\.(\\w+)")
}
