package app.notekea.feature.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.ui.language.textStringIn
import app.notekea.feature.chat.domain.language.ReplyLanguage
import org.jetbrains.compose.resources.StringResource

internal val LocalReplyLanguage = staticCompositionLocalOf { ReplyLanguage.ENGLISH }

@Composable
internal fun replyString(resource: StringResource, vararg arguments: Any): String =
    replyStringIn(LocalReplyLanguage.current, resource, *arguments)

@Composable
internal fun replyStringIn(language: ReplyLanguage, resource: StringResource, vararg arguments: Any): String =
    textStringIn(language.tag, resource, *arguments)
