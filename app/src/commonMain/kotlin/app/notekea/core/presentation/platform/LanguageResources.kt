package app.notekea.core.presentation.platform

import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/** The resources of the language [tag] ("es"), whatever the app's own. */
internal expect fun resourcesOf(tag: String): ResourceEnvironment

/** [resource] with its [arguments] in the language [tag], in English when that language has no such string. */
internal suspend fun stringIn(tag: String, resource: StringResource, vararg arguments: Any): String =
    getString(resourcesOf(tag), resource, *arguments)
