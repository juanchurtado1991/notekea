package app.notekea.chat.domain.sources

import app.notekea.chat.data.GhostModelJson
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The country a web search is made in, read by the model in whatever language it is said. */
class SearchCountryTest {
    private val engine = FakeLlmEngine()
    private val reader = CountryReader(engine, GhostModelJson())

    private fun reply(place: String, country: String) = """{"place":"$place","country":"$country"}"""

    private suspend fun codeOf(text: String, place: String, country: String): String? {
        engine.reply = { reply(place, country) }
        return reader.of(text)?.code
    }

    // Two languages' names were the only ones read: "in Österreich" was no country, and "en Chile" one by its "en".
    @Test
    fun `a country is read in any language, by itself or by a city of it`() = runTest {
        assertEquals(
            listOf("AT", "CL", "JP"),
            listOf(
                codeOf("wo kann ich in Österreich Zement kaufen", "in Österreich", "AT"),
                codeOf("¿dónde compro cemento en Valparaíso?", "en Valparaíso", "CL"),
                codeOf("東京で自転車を買いたい", "東京", "JP")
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
            SearchCountry(reader, "Which country? Peru", "Zement in Wien kaufen", home),
            SearchCountry(reader, null, "Zement in Wien kaufen", home),
            SearchCountry(reader, null, "Zement kaufen", home),
            SearchCountry(reader, "Which country? by the sea", "Zement kaufen", "")
        ).map { it.place()?.code }

        assertEquals(listOf("PE", "AT", "PT", null), places)
    }

    @Test
    fun `it is read once a turn`() = runTest {
        engine.reply = { reply("", "") }
        val country = SearchCountry(reader, null, "buy cement", "")
        repeat(3) { country.place() }
        assertEquals(1, engine.generated.size)
    }
}
