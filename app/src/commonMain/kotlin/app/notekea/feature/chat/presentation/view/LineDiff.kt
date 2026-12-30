package app.notekea.feature.chat.presentation.view

internal object LineDiff {
    class Change(val old: IntRange, val new: IntRange)

    fun of(old: String, new: String): Change {
        val oldWords = wordsOf(old)
        val newWords = wordsOf(new)

        val start = oldWords
            .zip(newWords)
            .takeWhile { (a, b) -> a.value == b.value }
            .size

        val most = minOf(oldWords.size, newWords.size) - start

        val end = oldWords
            .asReversed()
            .zip(newWords.asReversed())
            .take(n = most)
            .takeWhile { (a, b) -> a.value == b.value }
            .size

        return Change(rangeOf(old, oldWords, start, end), rangeOf(new, newWords, start, end))
    }

    private val WORD = Regex("\\S+")

    private fun wordsOf(text: String): List<MatchResult> = WORD.findAll(text).toList()

    private fun rangeOf(text: String, words: List<MatchResult>, start: Int, end: Int): IntRange {
        val changed = words.subList(start, words.size - end)

        val at = words.getOrNull(start)?.range?.first ?: text.length

        if (changed.isEmpty()) return at until at

        return changed.first().range.first..changed.last().range.last
    }
}
