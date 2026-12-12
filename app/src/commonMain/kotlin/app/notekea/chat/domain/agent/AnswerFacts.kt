package app.notekea.chat.domain.agent

/**
 * The dates and figures an answer lost: written in the loop's conclusion and in what was found, missing from the
 * answer written from them. "Write the announcement 2026-10-30" drafted, then answered "no dated task" (batch 13).
 */
internal object AnswerFacts {
    /** The dates and figures of [conclusion] that [found] writes as well and [answer] does not. */
    fun lost(conclusion: String, found: List<String>, answer: String): List<String> {
        val backed = factsOf(text = found.joinToString(separator = "\n"))
        val said = factsOf(text = answer)

        return factsOf(text = conclusion)
            .filter { fact ->
                fact in backed && fact !in said
            }
            .distinct()
    }

    // A date written whole (2026-10-30), or a figure of two digits or more (450, 2000, 9:30), each as a whole token:
    // one digit alone is a list's number or a count said in words as often.
    private fun factsOf(text: String): Set<String> = FACT
        .findAll(input = text)
        .map { it.value }
        .filter { fact ->
            fact.count { it.isDigit() } >= MIN_DIGITS
        }
        .toSet()

    private val FACT =
        Regex(pattern = "(?<![\\w.,:-])(\\d{4}-\\d{2}-\\d{2}|\\d+(?:[.,:]\\d+)*)(?![\\w-])")
    private const val MIN_DIGITS = 2
}
