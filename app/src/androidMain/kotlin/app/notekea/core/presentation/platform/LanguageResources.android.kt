package app.notekea.core.presentation.platform

import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.getSystemResourceEnvironment

internal actual fun resourcesOf(tag: String): ResourceEnvironment = getSystemResourceEnvironment()
