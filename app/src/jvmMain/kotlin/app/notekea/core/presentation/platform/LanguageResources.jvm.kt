package app.notekea.core.presentation.platform

import org.jetbrains.compose.resources.ResourceEnvironment

internal actual fun resourcesOf(tag: String): ResourceEnvironment = AppLocale.resourcesOf(tag)
