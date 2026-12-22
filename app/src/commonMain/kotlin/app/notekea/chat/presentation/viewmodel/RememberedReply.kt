package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionStep

/**
 * The reply under memory lines kept at once ("remember that…"), written by code in the chat's [language], as the
 * model's summary is worded for a card to confirm.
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
