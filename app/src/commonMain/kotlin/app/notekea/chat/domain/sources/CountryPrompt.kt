package app.notekea.chat.domain.sources

import app.notekea.chat.domain.prompt.ExamplesPrompt
import app.notekea.core.llm.domain.ChatMessage

/** The question [CountryReader] asks of a text, its examples and the shape of its reply. */
internal object CountryPrompt {
    const val PLACE = "place"
    const val COUNTRY = "country"
    const val ANY = "any"

    const val SYSTEM =
        "You read which country a text places something in: where it is to be bought or found, or where the person " +
            "lives, in whatever language it is written. Reply with JSON.\n\n" +
            "$PLACE: the words that name the country, or a city or a region of it, copied exactly as written. \"\" " +
            "when no words do: a person, a food or an animal called like a country is no place, and the language " +
            "of the text says nothing of where.\n" +
            "$COUNTRY: the ISO 3166 code of that country, two letters (GB for the United Kingdom); \"\" when $PLACE " +
            "is \"\". Of two places, the one to search in or to live in, not the one someone comes from. \"$ANY\" " +
            "when the text answers that the country does not matter, or that shops online will do."

    private val EXAMPLES = listOf(
        "wo kann ich in Graz Zement kaufen" to replyOf("in Graz", "AT"),
        "receta con chile y tomate" to replyOf("", ""),
        "je viens de Dakar et j'habite à Lyon" to replyOf("à Lyon", "FR"),
        "a birthday gift for Jordan" to replyOf("", ""),
        "which shops in Leeds sell lamps" to replyOf("in Leeds", "GB"),
        "onde compro uma bicicleta usada" to replyOf("", ""),
        "Which country? Georgia, please" to replyOf("Georgia", "GE"),
        "Which country? wherever you like" to replyOf("wherever you like", ANY),
        "In welchem Land? im Internet reicht" to replyOf("im Internet", ANY)
    )

    private const val MOST_CHARS = 60

    const val SCHEMA =
        "{\"type\":\"object\",\"properties\":{\"$PLACE\":{\"type\":\"string\",\"maxLength\":$MOST_CHARS}," +
            "\"$COUNTRY\":{\"type\":\"string\",\"pattern\":\"^([A-Z][A-Z]|$ANY)?$\"}}," +
            "\"required\":[\"$PLACE\",\"$COUNTRY\"]}"

    private fun replyOf(place: String, country: String): String =
        "{\"$PLACE\":\"$place\",\"$COUNTRY\":\"$country\"}"

    fun of(text: String): List<ChatMessage> = ExamplesPrompt.of(SYSTEM, EXAMPLES, text)
}
