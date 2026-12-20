package app.notekea.architecture

/** A test of a line's start: its tokens' span, its subject as written, the chars it tests. */
internal data class Tested(
    val start: Int,
    val end: Int,
    val subject: String,
    val chars: List<String>
)

/**
 * The tests of a line's start a file writes (`l.first() == '*'`, `l.startsWith('-')`), joined by `||` into chains
 * ([GrammarCopies]): a chain of one subject testing two list markers or more with a `*` reads a list's marker.
 */
internal class StartTests(private val operands: TokenOperands) {
    private val tests = mutableListOf<Tested>()

    fun add(start: Int, end: Int, subject: String, chars: List<String>) {
        tests += Tested(start = start, end = end, subject = subject, chars = chars)
    }

    /**
     * Where each chain that tests a list's markers starts, and the chars it tests: `l.first() == '*' || l.first() ==
     * '-'`, `l.trimStart().startsWith('*') || l.trimStart().startsWith('-')`.
     */
    fun markerSets(): List<Pair<Int, List<String>>> = chainsOf().mapNotNull { chain ->
        val chars = chain.flatMap { it.chars }
        val isList = chain.size > 1 && TextReads.isMarkerSet(chars = chars, isBlankRead = false)
        if (isList) chain.first().start to chars.distinct() else null
    }

    // The tests side by side, each joined to the one before by `||` on the same subject.
    private fun chainsOf(): List<List<Tested>> {
        val chains = mutableListOf<MutableList<Tested>>()

        tests.sortedBy { it.start }.forEach { test ->
            val last = chains.lastOrNull()?.last()

            val isNext =
                last != null &&
                    test.subject == last.subject &&
                    isJoined(end = last.end, start = test.start)

            if (isNext) chains.last() += test else chains += mutableListOf(test)
        }

        return chains
    }

    // Whether a test ending at [end] and one starting at [start] are joined by `||`, each in its parentheses or not:
    // `(l.first() == '*') || (l.first() == '-')`.
    private fun isJoined(end: Int, start: Int): Boolean {
        var or = end
        while (operands.textOf(at = or) == ")") or++
        var next = or + 1
        while (operands.textOf(at = next) == "(") next++
        return operands.textOf(at = or) == "||" && next == start
    }
}
