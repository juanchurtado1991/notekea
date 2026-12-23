package app.notekea.chat.domain.sources

/** What a text says of the country to search in. */
internal sealed interface CountryReading {
    data class In(val place: SearchPlace) : CountryReading

    /** Any country will do, or shops online: "me da igual". */
    data object Anywhere : CountryReading

    data object NotSaid : CountryReading

    /** The model's reply failed, or names a place no code or no words of the text stand for. */
    data object Unread : CountryReading
}
