package app.notekea.architecture

internal data class Tested(
    val start: Int,
    val end: Int,
    val subject: String,
    val chars: List<String>
)

internal class StartTests(private val operands: TokenOperands) {
    private val tests = mutableListOf<Tested>()

    fun add(start: Int, end: Int, subject: String, chars: List<String>) {
        tests += Tested(start, end, subject, chars)
    }

    fun markerSets(): List<Pair<Int, List<String>>> = chainsOf().mapNotNull { chain ->
        val chars = chain.flatMap { it.chars }
        val isList = chain.size > 1 && TextReads.isMarkerSet(chars, false)
        if (isList) chain.first().start to chars.distinct() else null
    }

    private fun chainsOf(): List<List<Tested>> {
        val chains = mutableListOf<MutableList<Tested>>()

        tests.sortedBy { it.start }.forEach { test ->
            val last = chains.lastOrNull()?.last()

            val isNext =
                last != null &&
                    test.subject == last.subject &&
                    isJoined(last.end, test.start)

            if (isNext) chains.last() += test else chains += mutableListOf(test)
        }

        return chains
    }

    private fun isJoined(end: Int, start: Int): Boolean {
        var or = end
        while (operands.textOf(at = or) == ")") or++
        var next = or + 1
        while (operands.textOf(at = next) == "(") next++
        return operands.textOf(at = or) == "||" && next == start
    }
}
