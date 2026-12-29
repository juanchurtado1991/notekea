package app.notekea.core.presentation.platform

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.resources.Res
import app.notekea.resources.download_cancel
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_LANGUAGE = "es"

/** The language what is shown is written in, by its tag, where it is not the app's: in a reply of the chat. */
val LocalTextLanguage = compositionLocalOf<String?> { null }

/** [resource] in the language of the place it is shown in ([LocalTextLanguage]), else the app's. */
@Composable
internal fun textString(resource: StringResource, vararg arguments: Any): String =
    LocalTextLanguage.current?.let { textStringIn(it, resource, *arguments) } ?: stringResource(resource, *arguments)

/** [resource] in the language [tag]; read at once, as a line a frame later would flicker. */
@Composable
internal fun textStringIn(tag: String, resource: StringResource, vararg arguments: Any): String =
    remember(tag, resource, arguments.toList()) {
        runBlocking { stringIn(tag, resource, *arguments) }
    }

@Preview
@Composable
private fun textStringPreview() {
    NotekeaPreviewThemes { Text(textString(Res.string.download_cancel)) }
}

@Preview
@Composable
private fun textStringInPreview() {
    NotekeaPreviewThemes { Text(textStringIn(PREVIEW_LANGUAGE, Res.string.download_cancel)) }
}
