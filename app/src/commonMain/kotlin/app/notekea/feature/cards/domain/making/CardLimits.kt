package app.notekea.feature.cards.domain.making

internal object CardLimits {
    fun droppedIn(answer: String, sentence: String): List<String> {
        val said = wordsOf(sentence)
        val answered = wordsOf(answer)

        val copied = said.indices.filter {
            said[it] in answered && said[it].any { char -> char.isDigit() }
        }

        val written = " ${answered.joinToString(" ")} "

        return LIMITS
            .filter { limit ->
                LIMITS.none { kept ->
                    " $kept " in " $limit " && " $kept " in written
                }
            }.filter { limit ->
                startsOf(limit = limit, words = said).any { start -> isNear(start, copied) }
            }
    }

    private fun startsOf(limit: String, words: List<String>): List<Int> {
        val parts = limit.split(' ')

        return words.indices.filter { start ->
            parts.indices.all {
                words.getOrNull(start + it) == parts[it]
            }
        }
    }

    private fun isNear(start: Int, copied: List<Int>): Boolean = copied.any {
        kotlin.math.abs(it - start) <= NEAR
    }

    private fun wordsOf(text: String): List<String> = CardWords.of(text, true)

    private const val NEAR = 3

    // A chosen exception to "no word lists": limit words are a closed set per language; "por" is deliberately absent.
    private val LIMITS = listOf(
        "hasta",
        "cada",
        "maximo",
        "minimo",
        "al menos",
        "como maximo",
        "como minimo",
        "menos de",
        "mas de",
        "up to",
        "each",
        "every",
        "per",
        "at most",
        "at least",
        "no more than",
        "less than",
        "more than"
    )
}
