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
    /** The place [text] names; null when it names none, or the reply copies no words of it or no code. */
    suspend fun of(text: String): SearchPlace? {
        val fields = ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            CountryPrompt.of(text),
            MAX_TOKENS,
            CountryPrompt.SCHEMA
        ) ?: return null

        val code = fields[CountryPrompt.COUNTRY].orEmpty()

        val words = CopiedWords.of(
            fields[CountryPrompt.PLACE].orEmpty(),
            text,
            CopiedWords.Copy.AS_WRITTEN
        )

        val isRead = words.isNotBlank() && countryNameOf(code) != null
        return if (isRead) SearchPlace(code, words) else null
    }

    private companion object {
        const val MAX_TOKENS = 80
    }
}
