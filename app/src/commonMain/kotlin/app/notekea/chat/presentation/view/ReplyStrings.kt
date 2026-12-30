package app.notekea.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.core.presentation.platform.textStringIn
import org.jetbrains.compose.resources.StringResource

/** The language the chat replies to a question in: the question's own, whatever the app's. */
internal val LocalReplyLanguage = staticCompositionLocalOf { ReplyLanguage.ENGLISH }

/** [resource] in the language of the question being answered ([LocalReplyLanguage]), with its [arguments]. */
@Composable
internal fun replyString(resource: StringResource, vararg arguments: Any): String =
    replyStringIn(LocalReplyLanguage.current, resource, *arguments)

/** [resource] in [language], whatever the app's own. */
@Composable
internal fun replyStringIn(language: ReplyLanguage, resource: StringResource, vararg arguments: Any): String =
    textStringIn(language.tag, resource, *arguments)
