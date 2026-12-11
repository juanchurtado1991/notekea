package app.notekea.cards.domain

/**
 * A line of a note a card can come from: [shown] as the model reads it (a table's row with its columns' names), under
 * the note's [headings], outermost first. [isParallel] when its section tells the facts a sibling section tells of
 * another thing ([ParallelSections]): a card of it names that section.
 */
class StudiedLine internal constructor(
    val shown: String,
    val headings: List<String>,
    private val sentences: List<String>,
    val isParallel: Boolean = false
) {
    /** The sentence of the line that writes the most of [answer]: what a card of that answer comes from. */
    fun sentenceOf(answer: String): String {
        val asked = CardWords.namingOf(text = answer)

        val closest = sentences.maxByOrNull { sentence ->
            asked.count { CardWords.writes(text = sentence, word = it) }
        }

        return closest.orEmpty()
    }

    /** This line, [isParallel] when its section is one of [parallel]. */
    internal fun among(parallel: Set<List<String>>): StudiedLine = StudiedLine(
        shown = shown,
        headings = headings,
        sentences = sentences,
        isParallel = headings in parallel
    )
}
