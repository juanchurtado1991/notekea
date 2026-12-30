package app.notekea.architecture

internal object RegexText {
    const val LINE_START = '\u0004'
    const val OR = '\u0003'
    const val OTHER = '\u0005'

    const val GROUP_START = '\u0007'
    const val GROUP_END = '\u000E'

    const val LIST_CLASS = '\u000F'

    const val TAG_BOUNDARY = '\u0006'
    private const val ORDERED_END = '\u0002'
    private const val BACKSLASH = '\u0001'

    fun normalized(pattern: String): String {
        var read = quotedOf(pattern = pattern).replace("\\\\", BACKSLASH.toString())

        read = CODE_ESCAPE.replace(read) {
            "\\" + codeOf(it)
        }

        read = withBackreferences(read)
        read = LINE_ANCHORS.replace(read, "^")

        read = FLAGS.replace(read, "")

        read = DIGIT_PROPERTY.replace(read, "\\\\d")

        read = PROPERTY.replace(read, OTHER.toString())

        read = withoutNegativeLooks(read)
        read = GROUP_OPEN.replace(read, "(")

        read = SPACE.replace(read) {
            val quantifier = it.groupValues[1]

            when {
                quantifier == "?" || quantifier == "{0,1}" -> "(| )"
                isOptional(quantifier) -> ""
                else -> " "
            }
        }

        read = MARKERS.replace(read, LIST_CLASS.toString())

        read = BOXES.replace(read, "x")
        read = CLASS.replace(read) { classOf(it.value) }

        read = ORDERED.replace(read) {
            it.groupValues[1] + it.groupValues[2] + ORDERED_MARK
        }

        read = read.replace("\\n", LINE_START.toString())

        read = read.replace('\n', LINE_START)

        read = ANCHOR.replace(read, LINE_START.toString())

        read = END.replace(read, "")
        return withGroupsRead(withRepeatsWritten(read))
    }

    private fun withRepeatsWritten(pattern: String): String {
        var read = pattern

        read = GROUP_REPEAT.replace(read) {
            val inner = it.groupValues[1]
            repeated(if ('|' in inner) "($inner)" else inner, it.groupValues[2])
        }

        read = REPEAT.replace(read) {
            val (atom, least, most) = it.destructured
            val upper = most.removePrefix(",").toIntOrNull()
            val isMany = most == "," || (upper ?: least.toInt()) >= 2

            runOf(
                atom,
                least.toInt(),
                isMany
            )
        }

        read = OPTIONAL_GROUP.replace(read) { "(${it.groupValues[1]}|)" }

        read = OPTIONAL.replace(read) {
            val (atom, quantifier) = it.destructured

            runOf(
                atom,
                0,
                quantifier == "*"
            )
        }

        read = ONE_OR_MORE.replace(read) {
            runOf(
                it.groupValues[1],
                1,
                true
            )
        }

        return GROUP_QUANTIFIER.replace(read, ")")
    }

    private fun withGroupsRead(pattern: String): String {
        var read = pattern

        read = ALTERNATIVE.replace(read, OR.toString())

        read = GROUP.replace(read) {
            if (it.value == "(") "$GROUP_START" else "$GROUP_END"
        }

        read = BOUNDARY.replace(read, "")
        read = DIGIT.replace(read, "0")

        read = CLASS_ESCAPE.replace(read, OTHER.toString())

        read = ANY_CHAR.replace(read, OTHER.toString())

        return ESCAPED.replace(read) {
            it.groupValues[1]
        }
    }

    fun decoded(pattern: String): String {
        var read = quotedOf(pattern = pattern).replace("\\\\", BACKSLASH.toString())

        read = CODE_ESCAPE.replace(read) {
            "\\" + codeOf(it)
        }

        read = ONE_CHAR.replace(read) { one ->
            one
                .groupValues
                .drop(n = 1)
                .joinToString("")
        }

        return PUNCTUATION_ESCAPE.replace(read) {
            it.groupValues[1]
        }
    }

    fun isLineEnding(pattern: String): Boolean = LINE_END.containsMatchIn(
        quotedOf(pattern = pattern).replace("\\\\", BACKSLASH.toString())
    )

    private fun withBackreferences(pattern: String): String {
        val groups = mutableListOf<String>()
        val named = mutableMapOf<String, String>()
        val open = ArrayDeque<Pair<Int, String?>>()
        var at = 0

        while (at < pattern.length) {
            when (pattern[at]) {
                '\\' -> {
                    at++
                }

                '[' -> {
                    at = classEnd(pattern, at)
                }

                '(' -> {
                    open.addLast(at to captureOf(pattern, at))
                }

                ')' -> {
                    open.removeLastOrNull()?.let { (start, name) ->
                        val inner = pattern.substring(start + 1, at)

                        if (name != null) groups += inner.removePrefix(name)
                        val isNamed = name != null && name.isNotEmpty()
                        if (isNamed) named[name] = inner.removePrefix(name)
                    }
                }
            }

            at++
        }

        return BACKREFERENCE.replace(pattern) {
            val (number, name) = it.destructured
            val held = number.toIntOrNull()?.let { groups.getOrNull(it - 1) } ?: named[name]

            held?.let { inner ->
                if ('|' in inner) "(?:$inner)" else inner
            } ?: it.value
        }
    }

    private fun captureOf(pattern: String, open: Int): String? {
        val name = NAMED_GROUP
            .matchAt(pattern, open + 1)
            ?.value

        return name ?: if (pattern.getOrNull(index = open + 1) == '?') null else ""
    }

    private fun quotedOf(pattern: String): String = QUOTED.replace(pattern) { quoted ->
        quoted
            .groupValues[1]
            .map {
                if (it.isLetterOrDigit()) "$it" else "\\$it"
            }.joinToString("")
    }

    private fun withoutNegativeLooks(pattern: String): String {
        val read = StringBuilder()
        var at = 0

        while (at < pattern.length) {
            val look = NEGATIVE_LOOKS.firstOrNull {
                pattern.startsWith(it, at)
            }

            val isEscaped = at > 0 && pattern[at - 1] == '\\'

            if (look == null || isEscaped) {
                read.append(pattern[at])
                at++
                continue
            }

            val end = groupEnd(pattern, at)

            val looked = pattern.substring(at, end)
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
                '[' -> at = classEnd(pattern, at)
                '(' -> depth++
                ')' -> if (--depth == 0) return at + 1
            }

            at++
        }

        return at
    }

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

    private fun codeOf(escape: MatchResult): Char {
        val (byte, unicode, braced, octal, name) = escape.destructured

        return when {
            octal.isNotEmpty() -> {
                octal.toInt(8).toChar()
            }

            name.isNotEmpty() -> {
                runCatching { Character.codePointOf(name).toChar() }.getOrDefault(OTHER)
            }

            else -> {
                (byte + unicode + braced).toInt(16).toChar()
            }
        }
    }

    private fun isOptional(quantifier: String): Boolean =
        quantifier == "*" ||
            quantifier == "?" ||
            quantifier.startsWith("{0")

    private fun repeated(atom: String, count: String): String = atom.repeat(count.toInt())

    private fun runOf(atom: String, least: Int, isMany: Boolean): String {
        val char = atom.last()

        val isMark =
            atom.length <= 2 &&
                char in MARK_CHARS &&
                char !in WORD_CHARS

        val isPaired =
            isMark &&
                isMany &&
                char in PAIRED_CHARS

        val count = when {
            isPaired -> maxOf(least, 2)
            isMark -> maxOf(least, 1)
            else -> least
        }

        return atom.repeat(count)
    }

    private fun classOf(written: String): String {
        if (written.startsWith("[^")) return OTHER.toString()

        val inside = written.substring(1, written.length - 1)

        val chars = charsOf(inside)
        val solid = chars.filterNot { it.isWhitespace() }
        val marks = marksOf(inside)

        return when {
            chars.isEmpty() -> {
                OTHER.toString()
            }

            chars.all { it == ' ' || it == '\t' } -> {
                " "
            }

            chars.count { it in LIST_MARKERS } >= 2 && chars.none { it.isLetterOrDigit() } -> {
                "$LIST_CLASS"
            }

            chars.size >= 2 && chars.all { it in " xX" } -> {
                "x"
            }

            chars == setOf('.', ')') -> {
                ORDERED_END.toString()
            }

            chars.any { it.isDigit() } && chars.all { it.isLetterOrDigit() } -> {
                "0"
            }

            chars.size == 1 -> {
                "\\" + chars.single()
            }

            solid.size == 1 -> {
                "\\" + solid.single()
            }

            chars.all { it in "`~" } -> {
                "\\`"
            }

            marks.isNotEmpty() -> {
                membersOf(marks, chars.size > marks.size)
            }

            else -> {
                OTHER.toString()
            }
        }
    }

    private fun membersOf(marks: Set<Char>, isOtherHeld: Boolean): String {
        val members = marks.map { "\\$it" } + listOfNotNull(OTHER.toString().takeIf { isOtherHeld })
        return members.joinToString("|", "(", ")")
    }

    // A range counts only if it holds no letter or digit; `_`, `-` and `=` only in classes without words.
    private fun marksOf(inside: String): Set<Char> {
        val chars = charsOf(inside, false)
        val isLetter = charsOf(inside = inside).any { it.isLetterOrDigit() }

        val isWords =
            isLetter ||
                OTHER in inside ||
                WORD_CLASS.containsMatchIn(inside)

        return chars
            .filter {
                it in MARK_CHARS && (it !in WORD_CHARS || !isWords)
            }.toSet()
    }

    private fun charsOf(inside: String, isWordRangeKept: Boolean = true): Set<Char> {
        val chars = mutableSetOf<Char>()
        var at = 0

        while (at < inside.length) {
            val isEscape = inside[at] == '\\' && at + 1 < inside.length
            if (isEscape) at++
            val char = if (isEscape) ESCAPES[inside[at]] ?: inside[at] else inside[at]

            val isRange = at + 2 < inside.length && inside[at + 1] == '-'

            if (isRange) {
                val range = char..inside[at + 2]
                val isKept = isWordRangeKept || range.none { it.isLetterOrDigit() }
                if (isKept) range.forEach { chars += it }
                at += 3
            } else {
                chars += char
                at++
            }
        }

        return chars
    }

    private const val LIST_MARKERS = "-*+"

    private const val MARK_CHARS = "#>`[]!|~*_-="
    private const val PAIRED_CHARS = "*_~"

    private const val WORD_CHARS = "_-="
    private val WORD_CLASS = Regex("\\\\[wdWDpP]")
    private const val ORDERED_MARK = "1\\."
    private val CODE_ESCAPE = Regex(
        "\\\\(?:x([0-9a-fA-F]{2})|u([0-9a-fA-F]{4})|x\\{([0-9a-fA-F]+)}" +
            "|0([0-3]?[0-7]{1,2})|N\\{([^}]+)})"
    )
    private val ANY_CHAR = Regex("(?<!\\\\)\\.")
    private val DIGIT_PROPERTY = Regex("\\\\p\\{(?:Nd|N|Digit|IsDigit|javaDigit)}")
    private val PROPERTY = Regex("\\\\[pP]\\{\\w+}")
    private const val LOOK_BEHIND = "(?<!"
    private const val TAG_MARK = '#'
    private val NEGATIVE_LOOKS = listOf("(?!", LOOK_BEHIND)
    private val ESCAPES = mapOf('t' to '\t', 's' to ' ', 'n' to '\n')
    private val QUOTED = Regex("\\\\Q(.*?)\\\\E")
    private val FLAGS = Regex("\\(\\?[a-zA-Z]+\\)")
    private val GROUP_OPEN = Regex("\\(\\?(?:<[A-Za-z]\\w*>|<=|<!|:|=|!)")
    private val SPACE = Regex("(?:\\\\s|\\\\h|\\[(?: |\\\\t)+]| )(\\{\\d+(?:,\\d*)?}|[*+?])?")
    private val MARKERS = Regex("\\((?:\\\\?[-*+])(?:\\|\\\\?[-*+])+\\)")
    private val BOXES = Regex("\\([ xX](?:\\|[ xX])+\\)")
    private val CLASS = Regex("(?<!\\\\)\\[\\^?\\]?(?:\\\\.|[^\\]\\\\])*\\]")
    private val ORDERED =
        Regex("(\\(?)(?:\\\\d|0)(?:\\+|\\*|\\{\\d+(?:,\\d*)?})(\\)?)(?:\\\\\\.|\\\\\\)|\u0002)(?!\\\\d|\\d)")
    private val ANCHOR = Regex("(?<!\\\\)\\^")
    private val LINE_ANCHORS = Regex("\\\\[AR]")
    private val LINE_END = Regex("(?<!\\\\)\\$|\\\\[zZ]")
    private val BACKREFERENCE = Regex("\\\\(?:([1-9])|k<([A-Za-z]\\w*)>)")
    private val NAMED_GROUP = Regex("\\?<[A-Za-z]\\w*>")
    private val ONE_CHAR = Regex("\\[(\\\\?)([^\\]\\\\])]|\\((?:\\?:)?(\\\\?)([^()\\\\])\\)")
    private val PUNCTUATION_ESCAPE = Regex("\\\\([^\\w\\s])")
    private val END = Regex("(?<!\\\\)\\$")
    private val GROUP_REPEAT = Regex("\\(([^()]*)\\)\\{(\\d+)(?:,\\d*)?}")
    private val REPEAT = Regex("(\\\\.|[^\\\\{}()|])\\{(\\d+)(,\\d*)?}")
    private val OPTIONAL = Regex("(\\\\.|[^\\\\()|\u0004])([*?])")
    private val OPTIONAL_GROUP = Regex("\\(([^()]*)\\)[*?]")
    private val ONE_OR_MORE = Regex("(\\\\.|[^\\\\()|])\\+")
    private val GROUP_QUANTIFIER = Regex("\\)[*+?]")
    private val ALTERNATIVE = Regex("(?<!\\\\)\\|")
    private val GROUP = Regex("(?<!\\\\)[()]")
    private val BOUNDARY = Regex("\\\\[bB]")
    private val DIGIT = Regex("\\\\d")
    private val CLASS_ESCAPE = Regex("\\\\[DwWsS]")
    private val ESCAPED = Regex("\\\\(.)")
}
