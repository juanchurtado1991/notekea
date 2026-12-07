package app.notekea.chat.presentation.view

import app.notekea.chat.domain.language.ReplyLanguage
import org.jetbrains.compose.resources.StringResource

/**
 * What the attached file's card offers: its [label], and its request in the app's language ([request]), asked in
 * the chat's own when it has one ([english], [spanish]): a Spanish chat asked in English answered in English.
 */
internal data class AttachedAction(
    val label: StringResource,
    val request: StringResource,
    val english: StringResource,
    val spanish: StringResource
) {
    fun requestIn(language: ReplyLanguage?): StringResource = when (language) {
        ReplyLanguage.SPANISH -> spanish
        ReplyLanguage.ENGLISH -> english
        null -> request
    }
}
