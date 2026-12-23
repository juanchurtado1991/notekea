package app.notekea.chat.domain.sources

import app.notekea.chat.domain.turn.TaskPart

/**
 * Where a turn's searches are made, read once, when the first one needs it: what was [answered] when asked for the
 * country, else the one the request [said] names, else the one the memory says the person [lives] in; null when none
 * says it.
 */
internal class SearchCountry(
    private val reader: CountryReader,
    private val answered: TaskPart.Answered?,
    private val said: String,
    private val lives: String
) {
    private var isRead = false
    private var place: SearchPlace? = null

    suspend fun place(): SearchPlace? {
        if (!isRead) {
            place = answered?.let { answeredIn(it) }
                ?: namedIn(said)
                ?: lives.takeIf { it.isNotEmpty() }?.let { namedIn(it) }

            isRead = true
        }

        return place
    }

    // An answer no country was read in is searched with as it was written: the same question again gets it again.
    private suspend fun answeredIn(answered: TaskPart.Answered): SearchPlace? =
        when (val reading = reader.of("${answered.question} ${answered.answer}")) {
            is CountryReading.In -> reading.place
            CountryReading.Anywhere -> SearchPlace(null, "")
            CountryReading.NotSaid -> null
            CountryReading.Unread -> SearchPlace(null, answered.answer.trim().take(MOST_CHARS))
        }

    // Only an answer says anywhere: "search online where I can buy a lamp" does not say the country is no matter.
    private suspend fun namedIn(text: String): SearchPlace? = (reader.of(text) as? CountryReading.In)?.place

    private companion object {
        const val MOST_CHARS = 60
    }
}
