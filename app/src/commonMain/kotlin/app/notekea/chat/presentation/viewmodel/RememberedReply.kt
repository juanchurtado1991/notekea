package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionStep

/**
 * The reply under lines the chat kept at once ("remember that…"), written by the code in the chat's [language]: the
 * model's summary is written for a card to confirm, "Please confirm to finalize" over a line already kept.
 */
internal object RememberedReply {
    fun of(steps: List<ActionStep>, language: String?): String {
        val lines = steps
            .mapNotNull {
                it.text?.trim()?.takeIf(String::isNotEmpty)
            }.joinToString("; ")

        val isSpanish = language == SPANISH
        return if (isSpanish) "Lo recordaré: $lines." else "I'll remember that: $lines."
    }

    private const val SPANISH = "Spanish"
}
