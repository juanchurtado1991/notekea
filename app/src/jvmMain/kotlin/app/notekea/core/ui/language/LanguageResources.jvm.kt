package app.notekea.core.ui.language

import org.jetbrains.compose.resources.ResourceEnvironment

internal actual fun resourcesOf(tag: String): ResourceEnvironment = AppLocale.resourcesOf(tag)
