package app.notekea.feature.cards.domain.studied

import app.notekea.feature.cards.domain.making.CardWords

class StudiedLine internal constructor(
    val shown: String,
    val headings: List<String>,
    private val sentences: List<String>,
    val isParallel: Boolean = false
) {
    fun sentenceOf(answer: String): String {
        val asked = CardWords.namingOf(answer)

        val closest = sentences.maxByOrNull { sentence ->
            asked.count { CardWords.writes(sentence, it) }
        }

        return closest.orEmpty()
    }

    internal fun among(parallel: Set<List<String>>): StudiedLine = StudiedLine(
        shown,
        headings,
        sentences,
        headings in parallel
    )
}
