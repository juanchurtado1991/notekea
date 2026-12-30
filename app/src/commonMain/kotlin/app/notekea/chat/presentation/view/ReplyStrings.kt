package app.notekea.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.core.presentation.platform.textStringIn
import org.jetbrains.compose.resources.StringResource

internal val LocalReplyLanguage = staticCompositionLocalOf { ReplyLanguage.ENGLISH }

@Composable
internal fun replyString(resource: StringResource, vararg arguments: Any): String =
    replyStringIn(LocalReplyLanguage.current, resource, *arguments)

@Composable
internal fun replyStringIn(language: ReplyLanguage, resource: StringResource, vararg arguments: Any): String =
    textStringIn(language.tag, resource, *arguments)
