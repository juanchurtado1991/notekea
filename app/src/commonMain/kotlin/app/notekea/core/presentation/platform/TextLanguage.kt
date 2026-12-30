package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

val LocalTextLanguage = compositionLocalOf<String?> { null }

@Composable
internal fun textString(resource: StringResource, vararg arguments: Any): String =
    LocalTextLanguage.current?.let { textStringIn(it, resource, *arguments) } ?: stringResource(resource, *arguments)

/** Read at once, as a line appearing a frame later would flicker. */
@Composable
internal fun textStringIn(tag: String, resource: StringResource, vararg arguments: Any): String =
    remember(tag, resource, arguments.toList()) {
        runBlocking { stringIn(tag, resource, *arguments) }
    }
