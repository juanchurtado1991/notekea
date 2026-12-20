package app.notekea.architecture

/**
 * A regex read as the text it matches, so its tokens are found whatever the spelling ([MarkdownTokens]): escapes
 * undone, counted repeats written out (`\[{2}` is `[[`), spaces and classes of markers made one character, a line's
 * start marked as [LINE_START] and an alternative's start as [OR]; a digit is `0`, any other class or escape [OTHER].
 */
internal object RegexText {
    const val LINE_START = '\u0004'
    const val OR = '\u0003'
    const val OTHER = '\u0005'

    /** Where a group opens and closes, its alternatives apart by [OR]. */
    const val GROUP_START = '\u0007'
    const val GROUP_END = '\u000E'

    /** A class or an alternation of two list markers or more: `[-*+]`, `(-|\*)`. */
    const val LIST_CLASS = '\u000F'

    /** A `(?<!…#…)`: what follows starts no tag's word, as a tag's own rule says. */
    const val TAG_BOUNDARY = '\u0006'
    private const val ORDERED_END = '\u0002'
    private const val BACKSLASH = '\u0001'

    fun normalized(pattern: String): String {
        var read = quotedOf(pattern = pattern).replace(
            oldValue = "\\\\",
            newValue = BACKSLASH.toString()
        )

        read = CODE_ESCAPE.replace(input = read) {
            "\\" + codeOf(escape = it)
        }

        read = FLAGS.replace(input = read, replacement = "")

        read = DIGIT_PROPERTY.replace(input = read, replacement = "\\\\d")

        read = PROPERTY.replace(
            input = read,
            replacement = OTHER.toString()
        )

        read = withoutNegativeLooks(pattern = read)
        read = GROUP_OPEN.replace(input = read, replacement = "(")

        read = SPACE.replace(input = read) {
            if (isOptional(quantifier = it.groupValues[1])) {
                ""
            } else {
                " "
            }
        }

        read = MARKERS.replace(
            input = read,
            replacement = LIST_CLASS.toString()
        )

        read = BOXES.replace(input = read, replacement = "x")
        read = CLASS.replace(input = read) { classOf(written = it.value) }

        read = ORDERED.replace(input = read) {
            it.groupValues[1] + it.groupValues[2] + ORDERED_MARK
        }

        read = read.replace(
            oldValue = "\\n",
            newValue = LINE_START.toString()
        )

        read = read.replace(oldChar = '\n', newChar = LINE_START)

        read = ANCHOR.replace(
            input = read,
            replacement = LINE_START.toString()
        )

        read = END.replace(input = read, replacement = "")
        read = GROUP_REPEAT.replace(input = read) { repeated(it.groupValues[1], it.groupValues[2]) }
        read = REPEAT.replace(input = read) { repeated(it.groupValues[1], it.groupValues[2]) }
        read = OPTIONAL.replace(input = read, replacement = "")

        read = ONE_OR_MORE.replace(input = read) {
            it.groupValues[1]
        }

        read = GROUP_QUANTIFIER.replace(input = read, replacement = ")")

        read = ALTERNATIVE.replace(
            input = read,
            replacement = OR.toString()
        )

        read = GROUP.replace(input = read) {
            if (it.value == "(") "$GROUP_START" else "$GROUP_END"
        }

        read = BOUNDARY.replace(input = read, replacement = "")
        read = DIGIT.replace(input = read, replacement = "0")

        read = CLASS_ESCAPE.replace(
            input = read,
            replacement = OTHER.toString()
        )

        read = ANY_CHAR.replace(
            input = read,
            replacement = OTHER.toString()
        )

        return ESCAPED.replace(input = read) {
            it.groupValues[1]
        }
    }

    // `\Q…\E`, as Regex.escape writes a text: each character of it escaped instead.
    private fun quotedOf(pattern: String): String = QUOTED.replace(input = pattern) { quoted ->
        quoted
            .groupValues[1]
            .map {
                if (it.isLetterOrDigit()) "$it" else "\\$it"
            }
            .joinToString(separator = "")
    }

    // `(?!…)` and `(?<!…)` look for what is not there: what they hold is never matched text.
    private fun withoutNegativeLooks(pattern: String): String {
        val read = StringBuilder()
        var at = 0

        while (at < pattern.length) {
            val look = NEGATIVE_LOOKS.firstOrNull {
                pattern.startsWith(prefix = it, startIndex = at)
            }

            val isEscaped = at > 0 && pattern[at - 1] == '\\'

            if (look == null || isEscaped) {
                read.append(pattern[at])
                at++
                continue
            }

            val end = groupEnd(pattern = pattern, open = at)

            val looked = pattern.substring(startIndex = at, endIndex = end)
            val isTagBoundary = look == LOOK_BEHIND && TAG_MARK in looked

            if (isTagBoundary) read.append(TAG_BOUNDARY)
            at = end
        }

        return read.toString()
    }

    private fun groupEnd(pattern: String, open: Int): Int {
        var depth = 0
        var at = open

        while (at < pattern.length) {
            when (pattern[at]) {
                '\\' -> at++
                '[' -> at = classEnd(pattern = pattern, open = at)
                '(' -> depth++
                ')' -> if (--depth == 0) return at + 1
            }

            at++
        }

        return at
    }

    // The last character of the class [open] starts: a `]` right after `[` or `[^` is one of its characters.
    private fun classEnd(pattern: String, open: Int): Int {
        var at = open + 1
        if (pattern.getOrNull(index = at) == '^') at++
        if (pattern.getOrNull(index = at) == ']') at++

        while (at < pattern.length) {
            if (pattern[at] == ']') break
            if (pattern[at] == '\\') at++
            at++
        }

        return at
    }

    // The character an escape names: `\x23`, `\u0023`, `\x{23}`, `\043` or `\N{NUMBER SIGN}`.
    private fun codeOf(escape: MatchResult): Char {
        val (byte, unicode, braced, octal, name) = escape.destructured

        return when {
            octal.isNotEmpty() -> {
                octal.toInt(radix = 8).toChar()
            }

            name.isNotEmpty() -> {
                runCatching { Character.codePointOf(name).toChar() }.getOrDefault(OTHER)
            }

            else -> {
                (byte + unicode + braced).toInt(radix = 16).toChar()
            }
        }
    }

    private fun isOptional(quantifier: String): Boolean =
        quantifier == "*" ||
            quantifier == "?" ||
            quantifier.startsWith(prefix = "{0")

    private fun repeated(atom: String, count: String): String = atom.repeat(n = count.toInt())

    // A class as one character: a class of list markers is `-`, of a box's states `x`, of digits `\d`, of one
    // character that character; any other is [OTHER].
    private fun classOf(written: String): String {
        if (written.startsWith(prefix = "[^")) return OTHER.toString()

        val chars = charsOf(
            inside = written.substring(
                startIndex = 1,
                endIndex = written.length - 1
            )
        )

        val solid = chars.filterNot { it.isWhitespace() }

        return when {
            chars.isEmpty() -> OTHER.toString()
            chars.all { it == ' ' || it == '\t' } -> " "
            chars.count { it in LIST_MARKERS } >= 2 && chars.none { it.isLetterOrDigit() } -> "$LIST_CLASS"
            chars.size >= 2 && chars.all { it in " xX" } -> "x"
            chars == setOf('.', ')') -> ORDERED_END.toString()
            chars.any { it.isDigit() } && chars.all { it.isLetterOrDigit() } -> "0"
            chars.size == 1 -> "\\" + chars.single()
            solid.size == 1 -> "\\" + solid.single()
            chars.all { it in "`~" } -> "\\`"
            else -> OTHER.toString()
        }
    }

    private fun charsOf(inside: String): Set<Char> {
        val chars = mutableSetOf<Char>()
        var at = 0

        while (at < inside.length) {
            val isEscape = inside[at] == '\\' && at + 1 < inside.length
            if (isEscape) at++
            val char = if (isEscape) ESCAPES[inside[at]] ?: inside[at] else inside[at]

            val isRange = at + 2 < inside.length && inside[at + 1] == '-'

            if (isRange) {
                (char..inside[at + 2]).forEach { chars += it }
                at += 3
            } else {
                chars += char
                at++
            }
        }

        return chars
    }

    private const val LIST_MARKERS = "-*+"
    private const val ORDERED_MARK = "1\\."
    private val CODE_ESCAPE = Regex(
        pattern = "\\\\(?:x([0-9a-fA-F]{2})|u([0-9a-fA-F]{4})|x\\{([0-9a-fA-F]+)}" +
            "|0([0-3]?[0-7]{1,2})|N\\{([^}]+)})"
    )
    private val ANY_CHAR = Regex(pattern = "(?<!\\\\)\\.")
    private val DIGIT_PROPERTY = Regex(pattern = "\\\\p\\{(?:Nd|N|Digit|IsDigit|javaDigit)}")
    private val PROPERTY = Regex(pattern = "\\\\[pP]\\{\\w+}")
    private const val LOOK_BEHIND = "(?<!"
    private const val TAG_MARK = '#'
    private val NEGATIVE_LOOKS = listOf("(?!", LOOK_BEHIND)
    private val ESCAPES = mapOf('t' to '\t', 's' to ' ', 'n' to '\n')
    private val QUOTED = Regex(pattern = "\\\\Q(.*?)\\\\E")
    private val FLAGS = Regex(pattern = "\\(\\?[a-zA-Z]+\\)")
    private val GROUP_OPEN = Regex(pattern = "\\(\\?(?:<[A-Za-z]\\w*>|<=|<!|:|=|!)")
    private val SPACE =
        Regex(pattern = "(?:\\\\s|\\\\h|\\[(?: |\\\\t)+]| )(\\{\\d+(?:,\\d*)?}|[*+?])?")
    private val MARKERS = Regex(pattern = "\\((?:\\\\?[-*+])(?:\\|\\\\?[-*+])+\\)")
    private val BOXES = Regex(pattern = "\\([ xX](?:\\|[ xX])+\\)")
    private val CLASS = Regex(pattern = "(?<!\\\\)\\[\\^?\\]?(?:\\\\.|[^\\]\\\\])*\\]")
    private val ORDERED =
        Regex(pattern = "(\\(?)(?:\\\\d|0)(?:\\+|\\*|\\{\\d+(?:,\\d*)?})(\\)?)(?:\\\\\\.|\\\\\\)|\u0002)(?!\\\\d|\\d)")
    private val ANCHOR = Regex(pattern = "(?<!\\\\)\\^")
    private val END = Regex(pattern = "(?<!\\\\)\\$")
    private val GROUP_REPEAT = Regex(pattern = "\\(([^()]*)\\)\\{(\\d+)(?:,\\d*)?}")
    private val REPEAT = Regex(pattern = "(\\\\.|[^\\\\{}()|])\\{(\\d+)(?:,\\d*)?}")
    private val OPTIONAL = Regex(pattern = "(?:\\\\.|[^\\\\()|\u0004])[*?]|\\([^()]*\\)[*?]")
    private val ONE_OR_MORE = Regex(pattern = "(\\\\.|[^\\\\()|])\\+")
    private val GROUP_QUANTIFIER = Regex(pattern = "\\)[*+?]")
    private val ALTERNATIVE = Regex(pattern = "(?<!\\\\)\\|")
    private val GROUP = Regex(pattern = "(?<!\\\\)[()]")
    private val BOUNDARY = Regex(pattern = "\\\\[bB]")
    private val DIGIT = Regex(pattern = "\\\\d")
    private val CLASS_ESCAPE = Regex(pattern = "\\\\[DwWsS]")
    private val ESCAPED = Regex(pattern = "\\\\(.)")
}
