package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.ReplyLines

/**
 * The reply under memory lines kept at once ("remember that…"), written by code in the chat's language, as the
 * model's summary is worded for a card to confirm.
 */
internal class RememberedReply(private val replyLines: ReplyLines) {
    suspend fun of(steps: List<ActionStep>, language: String?): String {
        val lines = steps
            .mapNotNull {
                it.text?.trim()?.takeIf(String::isNotEmpty)
            }.joinToString(SEPARATOR)

        return replyLines.remembered(lines, ReplyLanguage.named(language))
    }

    private companion object {
        const val SEPARATOR = "; "
    }
}
