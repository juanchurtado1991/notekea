package app.notekea.chat.presentation.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.stringIn
import app.notekea.resources.Res
import app.notekea.resources.chat_not_found
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The language the chat replies to a question in, whatever the app's; null, the app's, until it is told. */
internal val LocalReplyLanguage = staticCompositionLocalOf<ReplyLanguage?> { ReplyLanguage.ENGLISH }

/** [resource] in the language of the question being answered ([LocalReplyLanguage]), with its [arguments]. */
@Composable
internal fun replyString(resource: StringResource, vararg arguments: Any): String = LocalReplyLanguage.current
    ?.let { replyStringIn(it, resource, *arguments) }
    ?: stringResource(resource, *arguments)

/** [resource] in [language], read in place as a desktop's stringResource is: a line a frame later would flicker. */
@Composable
internal fun replyStringIn(language: ReplyLanguage, resource: StringResource, vararg arguments: Any): String =
    remember(language, resource, arguments.toList()) {
        runBlocking { stringIn(language.tag, resource, *arguments) }
    }

@Preview
@Composable
private fun replyStringPreview() {
    NotekeaPreviewThemes {
        CompositionLocalProvider(LocalReplyLanguage provides ReplyLanguage.SPANISH) {
            Text(replyString(Res.string.chat_not_found))
        }
    }
}

@Preview
@Composable
private fun replyStringInPreview() {
    NotekeaPreviewThemes { Text(replyStringIn(ReplyLanguage.SPANISH, Res.string.chat_not_found)) }
}
