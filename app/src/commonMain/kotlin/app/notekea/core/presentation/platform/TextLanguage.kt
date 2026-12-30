package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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
