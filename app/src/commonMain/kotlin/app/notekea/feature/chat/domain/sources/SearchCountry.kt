package app.notekea.feature.chat.domain.sources

import app.notekea.feature.chat.domain.turn.TaskPart

internal class SearchCountry(
    private val reader: CountryReader,
    private val said: String,
    private val lives: String,
    private val answered: TaskPart.Answered?
) {
    private val read = mutableMapOf<String, CountryReading>()

    suspend fun place(query: String): SearchPlace? = namedIn(query)
        ?: answered?.let { answeredIn(it) }
        ?: namedIn(said)
        ?: lives.takeIf { it.isNotEmpty() }?.let { namedIn(it) }

    // An answer naming no country is searched as written, or the same question would be asked again.
    private suspend fun answeredIn(answered: TaskPart.Answered): SearchPlace? =
        when (val reading = readingOf("${answered.question} ${answered.answer}")) {
            is CountryReading.In -> reading.place
            CountryReading.Anywhere -> SearchPlace("", null)
            CountryReading.NotSaid -> null
            CountryReading.Unread -> SearchPlace(answered.answer.trim().take(MOST_CHARS), null)
        }

    private suspend fun namedIn(text: String): SearchPlace? = (readingOf(text) as? CountryReading.In)?.place

    private suspend fun readingOf(text: String): CountryReading = read.getOrPut(text) { reader.of(text) }

    private companion object {
        const val MOST_CHARS = 60
    }
}
