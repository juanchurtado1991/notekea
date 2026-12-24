package app.notekea.chat.domain.sources

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The country a web search is made in, read by the model in whatever language it is said. */
class SearchCountryTest {
    private val engine = FakeLlmEngine()
    private val reader = CountryReader(engine, GhostModelJson())

    private fun reply(place: String, country: String) = """{"place":"$place","country":"$country"}"""

    private fun answered(answer: String) = TaskPart.Answered("Which country?", answer, listOf("Anywhere"))

    private suspend fun codeOf(text: String, place: String, country: String): String? {
        engine.reply = { reply(place, country) }
        return (reader.of(text) as? CountryReading.In)?.place?.code
    }

    // Two languages' names were the only ones read: "in Österreich" was no country, and "en Chile" one by its "en".
    @Test
    fun `a country is read in any language, by itself or by a city of it`() = runTest {
        assertEquals(
            listOf("AT", "CL", "JP", "XK"),
            listOf(
                codeOf("wo kann ich in Österreich Zement kaufen", "in Österreich", "AT"),
                codeOf("¿dónde compro cemento en Valparaíso?", "en Valparaíso", "CL"),
                codeOf("東京で自転車を買いたい", "東京", "JP"),
                codeOf("ku mund të blej një llambë në Prishtinë", "në Prishtinë", "XK")
            )
        )
    }

    @Test
    fun `a country no words of the text say, or with no country's code, is none`() = runTest {
        assertEquals(
            listOf<String?>(null, null, null, null),
            listOf(
                codeOf("wo kann ich Zement kaufen", "in Deutschland", "DE"),
                codeOf("wo kann ich Zement kaufen", "", "DE"),
                codeOf("which shops in Leeds sell lamps", "in Leeds", "UK"),
                codeOf("una salsa de chile", "", "")
            )
        )
    }

    @Test
    fun `what was answered comes first, then the request, then where the memory says the person lives`() = runTest {
        engine.reply = { messages ->
            val said = messages.last().text

            when {
                "Peru" in said -> reply("Peru", "PE")
                "Wien" in said -> reply("in Wien", "AT")
                "Lisbon" in said -> reply("Lisbon", "PT")
                else -> reply("", "")
            }
        }

        val home = "I live in Lisbon"

        val places = listOf(
            SearchCountry(reader, "Zement in Wien kaufen", home, answered("Peru")),
            SearchCountry(reader, "Zement in Wien kaufen", home, null),
            SearchCountry(reader, "Zement kaufen", home, null),
            SearchCountry(reader, "Zement kaufen", "", answered("by the sea"))
        ).map { it.place()?.code }

        assertEquals(listOf("PE", "AT", "PT", null), places)
    }

    // "me da igual" was asked again, and so was a country the reply gave no code for, each time it was typed.
    @Test
    fun `an answer says a country, anywhere or nothing of it, and one that could not be read is searched as typed`() =
        runTest {
            suspend fun placeOf(answer: String, replied: String): SearchPlace? {
                engine.reply = { messages -> if (answer in messages.last().text) replied else reply("", "") }
                return SearchCountry(reader, "buy cement", "", answered(answer)).place()
            }

            assertEquals(
                listOf(
                    SearchPlace("Peru", "PE"),
                    SearchPlace("", null),
                    SearchPlace("", null),
                    null,
                    SearchPlace("Kurdistan", null),
                    SearchPlace("Perú", null)
                ),
                listOf(
                    placeOf("Peru", reply("Peru", "PE")),
                    placeOf("me da igual", reply("me da igual", "any")),
                    placeOf("egal, online", reply("", "any")),
                    placeOf("by the sea", reply("", "")),
                    placeOf("Kurdistan", reply("Kurdistan", "")),
                    placeOf("Perú", "no JSON")
                )
            )
        }

    @Test
    fun `a request that says online does not say any country will do`() = runTest {
        engine.reply = { reply("online", "any") }
        assertEquals(null, SearchCountry(reader, "buy a lamp online", "", null).place())
    }

    @Test
    fun `it is read once a turn`() = runTest {
        engine.reply = { reply("", "") }
        val country = SearchCountry(reader, "buy cement", "", null)
        repeat(3) { country.place() }
        assertEquals(1, engine.generated.size)
    }
}
