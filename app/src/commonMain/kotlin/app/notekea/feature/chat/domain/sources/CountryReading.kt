package app.notekea.feature.chat.domain.sources

internal sealed interface CountryReading {
    data class In(val place: SearchPlace) : CountryReading

    data object Anywhere : CountryReading

    data object NotSaid : CountryReading

    data object Unread : CountryReading
}
