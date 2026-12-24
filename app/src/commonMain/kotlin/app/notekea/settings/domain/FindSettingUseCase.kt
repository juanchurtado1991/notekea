package app.notekea.settings.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.settings.domain.SettingsPlace

/**
 * The one setting a text is about ("¿dónde pongo el token?" → [SettingsPlace.SYNC_TOKEN]): the chat model picks it from
 * what each does, so it is asked for in any language. Null when it is about none, and without a model.
 */
class FindSettingUseCase(private val llmEngine: LlmEngine) {
    suspend operator fun invoke(
        text: String,
        places: List<SettingsPlace> = SettingsPlace.entries
    ): SettingsPlace? {
        if (places.isEmpty() || text.isBlank()) return null
        val listed = places.joinToString("\n") { "${it.name}: ${it.about}" }

        val picked = ModelQuestion.jsonOf(
            llmEngine,
            listOf(
                ChatMessage(ChatRole.SYSTEM, "$INSTRUCTIONS\n\n$listed"),
                ChatMessage(ChatRole.USER, text)
            ),
            MAX_TOKENS,
            schemaOf(places)
        ) ?: return null

        return places.firstOrNull { quoted(it.name) in picked }
    }

    private fun schemaOf(places: List<SettingsPlace>): String {
        val names = (places.map { it.name } + NONE).joinToString(",") { quoted(it) }

        return """{"type":"object","properties":{"setting":{"type":"string","enum":[$names]}},""" +
            """"required":["setting"],"additionalProperties":false}"""
    }

    private fun quoted(name: String): String = "\"$name\""

    private companion object {
        const val NONE = "NONE"

        // Room for one name, written on its own line as the model indents it.
        const val MAX_TOKENS = 48
        const val INSTRUCTIONS =
            "The text is about an app's settings, in any language. Say which one of these settings a person would " +
                "open for it. $NONE when it is about no single one of them: something else, the settings as a " +
                "whole, or a general question."
    }
}
