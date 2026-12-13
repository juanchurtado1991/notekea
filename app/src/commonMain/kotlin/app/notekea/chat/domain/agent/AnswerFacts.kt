package app.notekea.chat.domain.agent

/**
 * The dates and figures an answer lost: written in the loop's conclusion and in what was found, missing from the
 * answer written from them. Figures are compared by their digits (1,550 and 1.550 are one), a date by its day as well.
 */
internal object AnswerFacts {
    /** The dates and figures of [conclusion] that [found] writes as well and [answer] does not. */
    fun lost(conclusion: String, found: List<String>, answer: String): List<String> {
        val backed = digitsOf(facts = factsOf(text = found.joinToString(separator = "\n")))

        val written = FACT
            .findAll(input = answer)
            .map { it.value }
            .toList()

        // Every number the answer writes, one digit too and its zeros trimmed, for a day: "5 de octubre".
        val said = written.map { it.trimStart('0') }
        val saidDigits = digitsOf(facts = written)

        return factsOf(text = conclusion)
            .filter { fact ->
                val isBacked = digitsOf(fact = fact) in backed
                isBacked && !isSaid(fact = fact, said = said, saidDigits = saidDigits)
            }
            .distinct()
    }

    // A figure said with the same digits, or a date said whole or as its day ("30 de octubre" for 2026-10-30): the
    // answer is in the person's language, its dates in its words.
    private fun isSaid(fact: String, said: List<String>, saidDigits: Set<String>): Boolean {
        val day = DATE
            .matchEntire(input = fact)
            ?.groupValues
            ?.get(1)
            ?.trimStart('0')

        val isDay = day != null && day in said
        return digitsOf(fact = fact) in saidDigits || isDay
    }

    // A date written whole (2026-10-30), or a figure of two digits or more (450, 2000, 9:30), each as a whole token:
    // one digit alone is a list's number or a count said in words as often.
    private fun factsOf(text: String): List<String> = FACT
        .findAll(input = text)
        .map { it.value }
        .filter { fact ->
            fact.count { it.isDigit() } >= MIN_DIGITS
        }
        .toList()

    private fun digitsOf(fact: String): String = fact.filter { it.isDigit() }

    private fun digitsOf(facts: List<String>): Set<String> =
        facts.mapTo(destination = HashSet()) { digitsOf(fact = it) }

    private val FACT =
        Regex(pattern = "(?<![\\w.,:])(\\d{4}-\\d{2}-\\d{2}|\\d+(?:[.,:]\\d+)*)(?![\\d-]|[.,:]\\d)")

    private val DATE = Regex(pattern = "\\d{4}-\\d{2}-(\\d{2})")
    private const val MIN_DIGITS = 2
}
