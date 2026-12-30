package app.notekea.core.presentation.platform

import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

internal expect fun resourcesOf(tag: String): ResourceEnvironment

internal suspend fun stringIn(tag: String, resource: StringResource, vararg arguments: Any): String =
    getString(resourcesOf(tag), resource, *arguments)
