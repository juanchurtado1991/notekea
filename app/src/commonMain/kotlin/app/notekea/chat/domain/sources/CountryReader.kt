package app.notekea.chat.domain.sources

import app.notekea.chat.domain.model.CopiedWords
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.fieldsOf
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.platform.countryNameOf

/** Reads which country a text names, by itself or by a place of it, in any language. */
internal class CountryReader(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    suspend fun of(text: String): CountryReading {
        val fields = ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            CountryPrompt.of(text),
            MAX_TOKENS,
            CountryPrompt.SCHEMA
        ) ?: return CountryReading.Unread

        val code = fields[CountryPrompt.COUNTRY].orEmpty()
        val written = fields[CountryPrompt.PLACE].orEmpty()
        val words = CopiedWords.of(written, text, CopiedWords.Copy.AS_WRITTEN).orEmpty()

        return when {
            code == CountryPrompt.ANY -> CountryReading.Anywhere
            written.isBlank() -> CountryReading.NotSaid
            words.isBlank() || countryNameOf(code) == null -> CountryReading.Unread
            else -> CountryReading.In(SearchPlace(words, code))
        }
    }

    private companion object {
        const val MAX_TOKENS = 80
    }
}
