package app.notekea.cards.domain

/**
 * A line of a note a card can come from: [shown] as the model reads it (a table's row with its columns' names), under
 * the note's [headings], outermost first.
 */
class StudiedLine internal constructor(
    val shown: String,
    val headings: List<String>,
    private val sentences: List<String>
) {
    /** The sentence of the line that writes the most of [answer]: what a card of that answer comes from. */
    fun sentenceOf(answer: String): String {
        val asked = CardWords.namingOf(text = answer)

        val closest = sentences.maxByOrNull { sentence ->
            asked.count { CardWords.writes(text = sentence, word = it) }
        }

        return closest.orEmpty()
    }
}
