package app.notekea.chat.domain.sources

import app.notekea.chat.domain.turn.TaskPart

/**
 * Where a turn's searches are made, each text read once, when the first search needs it: what was [answered] when
 * asked for the country, else the one the request [said] names, else the one the memory says the person [lives] in;
 * null when none says it.
 */
internal class SearchCountry(
    private val reader: CountryReader,
    private val said: String,
    private val lives: String,
    private val answered: TaskPart.Answered?
) {
    suspend fun place(): SearchPlace? = namedIn(said)
        ?: answered?.let { answeredIn(it) }
        ?: lives.takeIf { it.isNotEmpty() }?.let { namedIn(it) }

    // An answer no country was read in is searched with as it was written: the same question again gets it again.
    private suspend fun answeredIn(answered: TaskPart.Answered): SearchPlace? =
        when (val reading = readingOf("${answered.question} ${answered.answer}")) {
            is CountryReading.In -> reading.place
            CountryReading.Anywhere, CountryReading.NotSaid, CountryReading.Unread -> null
        }

    // Only an answer says anywhere: "search online where I can buy a lamp" does not say the country is no matter.
    private suspend fun namedIn(text: String): SearchPlace? = when (val reading = readingOf(text)) {
        is CountryReading.In -> reading.place
        CountryReading.Anywhere -> SearchPlace("", null)
        CountryReading.NotSaid, CountryReading.Unread -> null
    }

    private suspend fun readingOf(text: String): CountryReading = reader.of(text)
}
