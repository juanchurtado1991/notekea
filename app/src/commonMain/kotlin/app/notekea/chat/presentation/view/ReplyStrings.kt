package app.notekea.chat.presentation.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.resources.Res
import app.notekea.resources.chat_not_found
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The language the chat replies to a question in: the question's own (the app's strings are English). */
internal val LocalReplyLanguage = staticCompositionLocalOf { ReplyLanguage.ENGLISH }

/** [resource] in the language of the question being answered ([LocalReplyLanguage]), with its [arguments]. */
@Composable
internal fun replyString(resource: StringResource, vararg arguments: Any): String {
    val isSpanish = LocalReplyLanguage.current == ReplyLanguage.SPANISH

    val spanish = GENERAL_SPANISH[resource]
        ?: SECTION_SPANISH[resource]
        ?: MEMORY_SPANISH[resource]
        ?: STEPS_SPANISH[resource]
        ?: FEEDBACK_SPANISH[resource]
        ?: WEB_SAVE_SPANISH[resource]
        ?: resource

    val chosen = if (isSpanish) spanish else resource

    return if (arguments.isEmpty()) {
        stringResource(resource = chosen)
    } else {
        stringResource(chosen, *arguments)
    }
}

@Preview
@Composable
private fun replyStringPreview() {
    NotekeaPreviewThemes {
        CompositionLocalProvider(LocalReplyLanguage provides ReplyLanguage.SPANISH) {
            Text(text = replyString(resource = Res.string.chat_not_found))
        }
    }
}
