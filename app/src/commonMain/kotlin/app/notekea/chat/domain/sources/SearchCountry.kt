package app.notekea.chat.domain.sources

/**
 * The country a turn's searches are made in, read once, when the first one needs it: the one [answered] when asked for
 * it, else the one the request [said] names, else the one the memory says the person [lives] in.
 */
internal class SearchCountry(
    private val reader: CountryReader,
    private val answered: String?,
    private val said: String,
    private val lives: String
) {
    private var isRead = false
    private var place: SearchPlace? = null

    suspend fun place(): SearchPlace? {
        if (!isRead) {
            place = answered?.let { reader.of(it) }
                ?: reader.of(said)
                ?: lives.takeIf { it.isNotEmpty() }?.let { reader.of(it) }

            isRead = true
        }

        return place
    }
}
