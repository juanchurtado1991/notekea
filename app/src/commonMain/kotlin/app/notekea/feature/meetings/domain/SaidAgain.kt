package app.notekea.feature.meetings.domain

/** Whether two readings say the same: at least half of their letters are the same ones, in the same order. */
object SaidAgain {
    fun isSame(one: String, other: String): Boolean {
        val first = lettersOf(one)
        val second = lettersOf(other)
        return changesBetween(first, second) * 2 <= maxOf(first.length, second.length)
    }

    fun lettersOf(text: String): String = text.lowercase().filter { it.isLetterOrDigit() }

    /** The letters to put, take out or change to make [one] into [other] (Levenshtein). */
    private fun changesBetween(one: String, other: String): Int {
        var row = List(other.length + 1) { it }

        one.forEachIndexed { index, letter ->
            val next = mutableListOf(index + 1)

            other.forEachIndexed { at, match ->
                val changed = if (letter == match) row[at] else row[at] + 1
                next += minOf(row[at + 1] + 1, next[at] + 1, changed)
            }

            row = next
        }

        return row.last()
    }
}
